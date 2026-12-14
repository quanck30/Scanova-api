package com.quan.scanova.auth;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/*
      ファイル名：AuthController
      作成日：2026/12/03
      作成者：ディンビンクアン
 */
// A 認証・アカウント（api.md 9）。A-01 ログイン・A-02 ログアウト・A-03 ログイン状態の取得・A-04 パスワード変更
// A-05 端末登録は StudentDeviceController
@RestController
@RequestMapping("/auth")
public class AuthController {

    private final AuthService authService;

    /**
     * コントローラーを作る。
     *
     * @param authService 認証のサービス
     */
    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    /**
     * A-01 POST /api/v1/auth/login ログイン。
     * アプリにはボディの sessionToken でセッションIDを渡す。
     * Web にはボディに入れず、Set-Cookie で渡す（JavaScript から読めない HttpOnly の Cookie にするため）。
     * ログイン前なので AuthInterceptor の対象外（WebConfig）。
     *
     * @param request リクエストボディ（{@code @Valid} で形を確かめる。外れたら BAD_REQUEST）
     * @return 200 とログインの応答。Web は Set-Cookie 付き
     */
    @PostMapping("/login")
    public ResponseEntity<LoginResponse> login(@Valid @RequestBody LoginRequest request) {
        AuthService.LoginResult result = authService.login(request);

        if (request.client() == SessionClient.APP) {
            return ResponseEntity.ok(result.response());
        }
        return ResponseEntity.ok()
                .header(HttpHeaders.SET_COOKIE, SessionCookies.issue(result.sessionToken()).toString())
                .body(result.response());
    }

    /**
     * A-02 POST /api/v1/auth/logout ログアウト（api.md 9.4）。今のセッションだけを失効させ、204 を返す。
     * 既に失効した・期限切れのセッションでも 204 にするため、AuthInterceptor の対象外にして（WebConfig）、
     * セッションと Web の CSRF トークンはサービスの中で確かめる。nextAction が CHANGE_PASSWORD・REGISTER_DEVICE でも使える（api.md 9.2）。
     * Web（Bearer でない）には Max-Age=0 の Cookie を返して消す。
     *
     * @param request HTTP リクエスト
     * @return 204。Web は Cookie を消す Set-Cookie 付き
     */
    @PostMapping("/logout")
    @AllowedNextActions({NextAction.CHANGE_PASSWORD, NextAction.REGISTER_DEVICE})
    public ResponseEntity<Void> logout(HttpServletRequest request) {
        authService.logout(request);

        if (SessionAuthenticator.usesBearer(request)) {
            return ResponseEntity.noContent().build();
        }
        return ResponseEntity.noContent()
                .header(HttpHeaders.SET_COOKIE, SessionCookies.clear().toString())
                .build();
    }

    /**
     * A-03 GET /api/v1/auth/session ログイン状態の取得（api.md 9.5）。
     * 応答は A-01 と同じ形（sessionToken は返さない）。Web には Cookie のセッションIDから作り直した CSRF トークンを返す。
     * nextAction が CHANGE_PASSWORD・REGISTER_DEVICE でも使える（api.md 9.2）。
     *
     * @param auth    ログイン中の利用者（AuthInterceptor が確かめたもの）
     * @param request HTTP リクエスト（Web の Cookie を読むため）
     * @return 200 とログイン状態
     */
    @GetMapping("/session")
    @AllowedNextActions({NextAction.CHANGE_PASSWORD, NextAction.REGISTER_DEVICE})
    public LoginResponse session(AuthContext auth, HttpServletRequest request) {
        String sessionToken = auth.client() == SessionClient.WEB
                ? SessionAuthenticator.readSessionCookie(request) : null;
        return authService.currentSession(auth, sessionToken);
    }

    /**
     * A-04 PUT /api/v1/auth/password パスワード変更（api.md 9.6）。成功したら 204。
     * そのアカウントのセッションは今のものも含めてすべて失効するので、Web（Bearer でない）には
     * Max-Age=0 の Cookie を返して消す（api.md 9.2。失効したセッションの Cookie を残さないため）。
     * 仮パスワードのまま（CHANGE_PASSWORD）でも使える。端末未登録（REGISTER_DEVICE）では使えない（api.md 9.2 の表）。
     *
     * @param auth    ログイン中の利用者（AuthInterceptor が確かめたもの）
     * @param body    リクエストボディ（{@code @Valid} で形を確かめる。外れたら BAD_REQUEST）
     * @param request HTTP リクエスト（Web かどうかを見るため）
     * @return 204。Web は Cookie を消す Set-Cookie 付き
     */
    @PutMapping("/password")
    @AllowedNextActions(NextAction.CHANGE_PASSWORD)
    public ResponseEntity<Void> changePassword(AuthContext auth, @Valid @RequestBody ChangePasswordRequest body,
                                               HttpServletRequest request) {
        authService.changePassword(auth, body);

        if (SessionAuthenticator.usesBearer(request)) {
            return ResponseEntity.noContent().build();
        }
        return ResponseEntity.noContent()
                .header(HttpHeaders.SET_COOKIE, SessionCookies.clear().toString())
                .build();
    }
}
