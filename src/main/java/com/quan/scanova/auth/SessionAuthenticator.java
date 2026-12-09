package com.quan.scanova.auth;

import com.quan.scanova.account.Account;
import com.quan.scanova.account.AccountRepository;
import com.quan.scanova.account.AccountRole;
import com.quan.scanova.common.error.ApiException;
import com.quan.scanova.common.error.ErrorCode;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Clock;
import java.time.Instant;
import java.util.Optional;
import java.util.Set;

/*
      ファイル名：SessionAuthenticator
      作成日：2026/12/03
      作成者：ディンビンクアン
 */
// リクエストのセッションを確かめ、ログイン中の利用者（AuthContext）を作る（api.md 2.2・9.2）
// どの API でも検証順序の1番目「ログインセッション・CSRF トークン」にあたる
@Service
public class SessionAuthenticator {

    // Web の更新系で CSRF トークンを入れるヘッダー（api.md 2.2）
    public static final String CSRF_HEADER = "X-CSRF-Token";

    private static final String BEARER_PREFIX = "Bearer ";

    // CSRF トークンが必要なメソッド（更新系。api.md 2.2）
    private static final Set<String> UNSAFE_METHODS = Set.of("POST", "PUT", "PATCH", "DELETE");

    private final AuthSessionRepository authSessionRepository;
    private final AccountRepository accountRepository;
    private final Clock clock;

    /**
     * サービスを作る。
     *
     * @param authSessionRepository 認証セッション
     * @param accountRepository     アカウント
     * @param clock                 今の時刻を取る時計（テストで時刻を固定できるように）
     */
    public SessionAuthenticator(AuthSessionRepository authSessionRepository, AccountRepository accountRepository,
                                Clock clock) {
        this.authSessionRepository = authSessionRepository;
        this.accountRepository = accountRepository;
        this.clock = clock;
    }

    // リクエストから取り出したセッションID本体と、どこから届いたか（Bearer＝APP、Cookie＝WEB）
    private record Credential(String sessionToken, SessionClient client) {
    }

    /**
     * セッションを確かめ、有効期限を延ばして、ログイン中の利用者を返す。
     * セッションがない・期限切れ・失効済みなら SESSION_INVALID、Web の更新系で CSRF トークンが合わなければ CSRF_INVALID。
     * エラーのときはロールバックするので、有効期限は延びない。
     *
     * @param request HTTP リクエスト
     * @return ログイン中の利用者
     */
    @Transactional
    public AuthContext authenticate(HttpServletRequest request) {
        Instant now = Instant.now(clock);

        AuthSession session = findActiveSession(request, now)
                .orElseThrow(() -> new ApiException(ErrorCode.SESSION_INVALID));

        verifyCsrfIfRequired(session, request);

        session.touch(now);

        Account account = accountRepository.findById(session.getAccountId())
                // セッションがあるのにアカウントがないのはデータの不整合（SERVER_ERROR にしてログに残す）
                .orElseThrow(() -> new IllegalStateException(
                        "アカウントがありません: accountId=" + session.getAccountId()));

        NextAction nextAction = NextAction.decide(
                account.isMustChangePassword(),
                account.getRole() == AccountRole.STUDENT,
                session.getRegisteredDeviceId() != null);

        return new AuthContext(
                session.getAuthSessionId(),
                account.getAccountId(),
                account.getRole(),
                session.getClient(),
                nextAction,
                session.getRegisteredDeviceId());
    }

    /**
     * リクエストのセッションIDから、今使えるセッションを探す。有効期限は延ばさない。
     * A-02（ログアウト）は失効済みのセッションでもエラーにしないため、authenticate を通さずにこれを使う。
     *
     * @param request HTTP リクエスト
     * @param now     今の時刻
     * @return 使えるセッション。セッションIDがない・期限切れ・失効済み・送り方が利用元と合わないときは空
     */
    public Optional<AuthSession> findActiveSession(HttpServletRequest request, Instant now) {
        Credential credential = readCredential(request);
        if (credential == null) {
            return Optional.empty();
        }
        return authSessionRepository.findById(SessionTokens.hash(credential.sessionToken()))
                .filter(s -> s.isActiveAt(now))
                // アプリのセッションIDを Cookie で、Web のセッションIDを Bearer で送ってきたものも通さない
                .filter(s -> s.getClient() == credential.client());
    }

    /**
     * Web の更新系（POST・PUT・PATCH・DELETE）なら、X-CSRF-Token を確かめる。合わなければ CSRF_INVALID。
     * アプリと、Web の GET では何もしない（api.md 2.2）。
     *
     * @param session セッション
     * @param request HTTP リクエスト
     */
    public void verifyCsrfIfRequired(AuthSession session, HttpServletRequest request) {
        if (session.getClient() == SessionClient.WEB && UNSAFE_METHODS.contains(request.getMethod())) {
            verifyCsrf(session, request.getHeader(CSRF_HEADER));
        }
    }

    /**
     * Authorization: Bearer でセッションIDを送ってきたか（アプリか）を返す。
     * Web の Cookie を消す（Max-Age=0）かどうかを決めるのに使う（api.md 9.2・9.4）。
     *
     * @param request HTTP リクエスト
     * @return Bearer で送ってきたら true
     */
    public static boolean usesBearer(HttpServletRequest request) {
        String authorization = request.getHeader(HttpHeaders.AUTHORIZATION);
        return authorization != null && authorization.startsWith(BEARER_PREFIX);
    }

    /**
     * リクエストからセッションID本体を取り出す。
     * アプリは Authorization: Bearer、Web は Cookie SCANOVA_SESSION（api.md 2.2）。両方あれば Bearer を使う。
     *
     * @param request HTTP リクエスト
     * @return セッションID本体と利用元。どちらもなければ null
     */
    private Credential readCredential(HttpServletRequest request) {
        if (usesBearer(request)) {
            String token = request.getHeader(HttpHeaders.AUTHORIZATION).substring(BEARER_PREFIX.length()).trim();
            return token.isEmpty() ? null : new Credential(token, SessionClient.APP);
        }
        String cookieToken = readSessionCookie(request);
        return cookieToken == null ? null : new Credential(cookieToken, SessionClient.WEB);
    }

    /**
     * Cookie SCANOVA_SESSION の値を取り出す。A-02・A-03 でも使う。
     *
     * @param request HTTP リクエスト
     * @return Cookie の値。なければ null
     */
    public static String readSessionCookie(HttpServletRequest request) {
        Cookie[] cookies = request.getCookies();
        if (cookies == null) {
            return null;
        }
        for (Cookie cookie : cookies) {
            if (SessionCookies.NAME.equals(cookie.getName()) && !cookie.getValue().isEmpty()) {
                return cookie.getValue();
            }
        }
        return null;
    }

    /**
     * Web の更新系で、X-CSRF-Token がこのセッションのものかを確かめる。合わなければ CSRF_INVALID。
     * 比べるのはハッシュどうし。MessageDigest.isEqual は一致する文字数で時間が変わらない比べ方（推測されにくい）。
     *
     * @param session   セッション
     * @param csrfToken ヘッダーで届いた CSRF トークン
     */
    private void verifyCsrf(AuthSession session, String csrfToken) {
        if (csrfToken == null || csrfToken.isEmpty() || session.getCsrfTokenHash() == null) {
            throw new ApiException(ErrorCode.CSRF_INVALID);
        }
        byte[] expected = session.getCsrfTokenHash().getBytes(StandardCharsets.UTF_8);
        byte[] actual = SessionTokens.hash(csrfToken).getBytes(StandardCharsets.UTF_8);
        if (!MessageDigest.isEqual(expected, actual)) {
            throw new ApiException(ErrorCode.CSRF_INVALID);
        }
    }
}
