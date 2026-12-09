package com.quan.scanova.auth;

import com.quan.scanova.account.Account;
import com.quan.scanova.account.AccountRepository;
import com.quan.scanova.account.AccountRole;
import com.quan.scanova.account.AccountStatus;
import com.quan.scanova.admin.AdminRepository;
import com.quan.scanova.audit.AuditLog;
import com.quan.scanova.audit.AuditLogRepository;
import com.quan.scanova.common.Profile;
import com.quan.scanova.common.ProfileRepository;
import com.quan.scanova.common.ReviewStatus;
import com.quan.scanova.common.error.ApiException;
import com.quan.scanova.common.error.ErrorCode;
import com.quan.scanova.common.error.ErrorResponse;
import com.quan.scanova.common.label.CodeLabelService;
import com.quan.scanova.device.DeviceChangeRequest;
import com.quan.scanova.device.DeviceChangeRequestRepository;
import com.quan.scanova.device.RegisteredDevice;
import com.quan.scanova.device.RegisteredDeviceRepository;
import com.quan.scanova.student.Student;
import com.quan.scanova.student.StudentRepository;
import com.quan.scanova.teacher.TeacherRepository;
import jakarta.servlet.http.HttpServletRequest;
import org.hibernate.exception.ConstraintViolationException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

/*
      ファイル名：AuthService
      作成日：2026/12/03
      作成者：ディンビンクアン
 */
// A 認証・アカウント（api.md 9）。A-01 ログイン・A-02 ログアウト・A-03 ログイン状態の取得・A-04 パスワード変更・A-05 端末登録
@Service
public class AuthService {

    // bcrypt が扱えるパスワードの長さの上限（バイト）。これを超えると Spring Security は例外を投げる
    private static final int BCRYPT_MAX_BYTES = 72;

    // パスワードの条件（api.md 9.6）：8〜64文字、英字と数字を両方含む
    private static final int PASSWORD_MIN_LENGTH = 8;
    private static final int PASSWORD_MAX_LENGTH = 64;
    private static final Pattern HAS_LETTER = Pattern.compile("[A-Za-z]");
    private static final Pattern HAS_DIGIT = Pattern.compile("[0-9]");
    private static final String NEW_PASSWORD_FIELD = "newPassword";

    // audit_logs の対象種別・操作種別（db.md 8.1）
    private static final String AUDIT_TARGET_ACCOUNT = "ACCOUNT";
    private static final String AUDIT_TARGET_DEVICE = "DEVICE";
    private static final String AUDIT_ACTION_PASSWORD_CHANGE = "PASSWORD_CHANGE";
    private static final String AUDIT_ACTION_DEVICE_REGISTER = "DEVICE_REGISTER";

    // registered_devices の部分UNIQUE の索引名（V1__create_schema.sql）
    private static final String UQ_ACTIVE_DEVICE_IDENTIFIER = "uq_registered_devices_active_identifier";
    private static final String UQ_ACTIVE_DEVICE_STUDENT = "uq_registered_devices_active_student";

    private final AccountRepository accountRepository;
    private final AuthSessionRepository authSessionRepository;
    private final StudentRepository studentRepository;
    private final TeacherRepository teacherRepository;
    private final AdminRepository adminRepository;
    private final RegisteredDeviceRepository registeredDeviceRepository;
    private final DeviceChangeRequestRepository deviceChangeRequestRepository;
    private final CodeLabelService codeLabelService;
    private final SessionAuthenticator sessionAuthenticator;
    private final AuditLogRepository auditLogRepository;
    private final Clock clock;
    private final PasswordEncoder passwordEncoder = new BCryptPasswordEncoder();

    /**
     * サービスを作る。
     *
     * @param accountRepository             アカウント
     * @param authSessionRepository         認証セッション
     * @param studentRepository             学生
     * @param teacherRepository             先生
     * @param adminRepository               管理者
     * @param registeredDeviceRepository    登録端末
     * @param deviceChangeRequestRepository 端末変更申請
     * @param codeLabelService              表示ラベル
     * @param sessionAuthenticator          セッションの検証（A-02 で使う）
     * @param auditLogRepository            操作履歴（A-04・A-05 で使う）
     * @param clock                         今の時刻を取る時計（テストで時刻を固定できるように）
     */
    public AuthService(AccountRepository accountRepository,
                       AuthSessionRepository authSessionRepository,
                       StudentRepository studentRepository,
                       TeacherRepository teacherRepository,
                       AdminRepository adminRepository,
                       RegisteredDeviceRepository registeredDeviceRepository,
                       DeviceChangeRequestRepository deviceChangeRequestRepository,
                       CodeLabelService codeLabelService,
                       SessionAuthenticator sessionAuthenticator,
                       AuditLogRepository auditLogRepository,
                       Clock clock) {
        this.accountRepository = accountRepository;
        this.authSessionRepository = authSessionRepository;
        this.studentRepository = studentRepository;
        this.teacherRepository = teacherRepository;
        this.adminRepository = adminRepository;
        this.registeredDeviceRepository = registeredDeviceRepository;
        this.deviceChangeRequestRepository = deviceChangeRequestRepository;
        this.codeLabelService = codeLabelService;
        this.sessionAuthenticator = sessionAuthenticator;
        this.auditLogRepository = auditLogRepository;
        this.clock = clock;
    }

    // ログインの結果。Controller は WEB のときだけ sessionToken を Cookie に入れる（応答のボディには入れない）
    public record LoginResult(String sessionToken, LoginResponse response) {
    }

    /**
     * A-01 ログイン。api.md 9.3 の検証順序の1〜7を、上から順に確かめる。
     * 失敗の回数（手順3）はエラーを返しても保存したいので、ApiException ではロールバックしない。
     * 手順3より後で失敗したときは、まだ何も変えていないので保存されるものはない。
     *
     * @param request リクエストボディ（形の検証は Controller の {@code @Valid} で済んでいる）
     * @return 作ったセッションのトークンと応答
     */
    @Transactional(noRollbackFor = ApiException.class)
    public LoginResult login(LoginRequest request) {
            Instant now = Instant.now(clock);

        // 1. ボディの形（項目1つずつの検証は @Valid 済み。ここは項目をまたぐものだけ）
        validateDeviceIdentifier(request);

        // 2. ログインIDが制限中か
        Account account = findUnlockedAccount(request.loginId(), now);

        // 3. ログインIDとパスワード
        verifyPassword(account, request.password(), now);

        // 4. アカウントが有効か
        Profile profile = findLoginAllowedProfile(account);

        // 5. ロールと client の組合せ
        checkClient(account.getRole(), request.client());

        // 6. 学生なら端末
        RegisteredDevice device = null;
        if (profile instanceof Student student) {
            device = checkStudentDevice(student, request.deviceIdentifier());
        }

        // 7. セッションを作る
        return createSession(account, profile, device, request, now);
    }

    /**
     * 手順1：アプリ（APP）なのに端末識別情報がなければ BAD_REQUEST にする。
     *
     * @param request リクエストボディ
     */
    private void validateDeviceIdentifier(LoginRequest request) {
        boolean missing = request.deviceIdentifier() == null || request.deviceIdentifier().isBlank();
        if (request.client() == SessionClient.APP && missing) {
            throw new ApiException(ErrorCode.BAD_REQUEST, ErrorCode.BAD_REQUEST.getMessage(),
                    List.of(new ErrorResponse.FieldError("deviceIdentifier", "必須です")));
        }
    }

    /**
     * 手順2：ログインIDでアカウントを探し、ログインが止められていないことを確かめる。
     * 存在しないログインIDは INVALID_CREDENTIALS（失敗の回数は数えない。どちらが違うかは言わない）。
     *
     * @param loginId ログインID
     * @param now     今の時刻
     * @return アカウント
     */
    private Account findUnlockedAccount(String loginId, Instant now) {
        Account account = accountRepository.findByLoginId(loginId)
                .orElseThrow(() -> new ApiException(ErrorCode.INVALID_CREDENTIALS));
        if (account.isLockedAt(now)) {
            throw new ApiException(ErrorCode.LOGIN_LOCKED, ErrorCode.LOGIN_LOCKED.getMessage(),
                    Map.of("lockedUntil", account.getLockedUntil()));
        }
        return account;
    }

    /**
     * 手順3：パスワードを確かめる。違えば失敗を1回数えて INVALID_CREDENTIALS にする。
     * bcrypt は72バイトまでしか扱えないので、それより長いパスワードは確かめずに「違う」とする（正しいパスワードにはなりえない）。
     *
     * @param account  アカウント
     * @param password 送られたパスワード
     * @param now      今の時刻
     */
    private void verifyPassword(Account account, String password, Instant now) {
        boolean tooLong = password.getBytes(StandardCharsets.UTF_8).length > BCRYPT_MAX_BYTES;
        if (tooLong || !passwordEncoder.matches(password, account.getPasswordHash())) {
            account.recordLoginFailure(now);
            throw new ApiException(ErrorCode.INVALID_CREDENTIALS);
        }
    }

    /**
     * 手順4：アカウントが有効かを確かめ、プロフィールを返す。
     * accounts.status が DISABLED（管理者・システム管理者）、または在籍・在職でない（学生・先生）なら ACCOUNT_DISABLED。
     *
     * @param account アカウント
     * @return プロフィール。システム管理者はプロフィールを持たないので null
     */
    private Profile findLoginAllowedProfile(Account account) {
        if (account.getStatus() == AccountStatus.DISABLED) {
            throw new ApiException(ErrorCode.ACCOUNT_DISABLED);
        }
        Profile profile = findProfile(account);
        if (profile != null && !profile.isLoginAllowed()) {
            throw new ApiException(ErrorCode.ACCOUNT_DISABLED);
        }
        return profile;
    }

    /**
     * ロールに合うプロフィールの Repository を返す（ロールで分けるのはここだけ）。
     *
     * @param role ロール
     * @return Repository。システム管理者は null
     */
    private ProfileRepository<? extends Profile> profileRepositoryFor(AccountRole role) {
        return switch (role) {
            case STUDENT -> studentRepository;
            case TEACHER -> teacherRepository;
            case ADMIN -> adminRepository;
            case SYSTEM_ADMIN -> null;
        };
    }

    /**
     * 手順5：学生はアプリだけ、先生・管理者・システム管理者は Web だけでログインできる。
     *
     * @param role   ロール
     * @param client 利用元
     */
    private void checkClient(AccountRole role, SessionClient client) {
        SessionClient allowed = (role == AccountRole.STUDENT) ? SessionClient.APP : SessionClient.WEB;
        if (client != allowed) {
            throw new ApiException(ErrorCode.CLIENT_NOT_ALLOWED);
        }
    }

    /**
     * 手順6：学生の端末を確かめる（api.md 9.3 の表）。
     * 有効な登録端末がなければ通す（あとで端末登録。nextAction = REGISTER_DEVICE）。
     * 「端末利用不可」でもログインはできる（止まるのは QR 登録だけ）。
     *
     * @param student          学生
     * @param deviceIdentifier 送られた端末識別情報
     * @return 一致した登録端末。有効な登録端末がなければ null
     */
    private RegisteredDevice checkStudentDevice(Student student, String deviceIdentifier) {
        RegisteredDevice device = registeredDeviceRepository
                .findByStudentIdAndDeletedAtIsNull(student.getStudentId())
                .orElse(null);
        if (device == null) {
            return null;
        }
        if (device.getDeviceIdentifier().equals(deviceIdentifier)) {
            if (device.isLoginBlocked()) {
                throw new ApiException(ErrorCode.DEVICE_LOGIN_BLOCKED);
            }
            return device;
        }
        boolean changePending = deviceChangeRequestRepository
                .existsByStudentIdAndReviewResult(student.getStudentId(), ReviewStatus.PENDING);
        throw new ApiException(changePending ? ErrorCode.DEVICE_CHANGE_PENDING : ErrorCode.DEVICE_MISMATCH);
    }

    /**
     * 手順7：セッションを作って保存し、応答を作る。
     * 失敗の回数を元に戻す。学生なら、ほかの有効なセッションを LOGIN_ELSEWHERE で失効させる（学生のセッションは1つだけ）。
     *
     * @param account アカウント
     * @param profile プロフィール（システム管理者は null）
     * @param device  一致した登録端末（学生で登録済みのときだけ。それ以外は null）
     * @param request リクエストボディ
     * @param now     今の時刻
     * @return 作ったセッションのトークンと応答
     */
    private LoginResult createSession(Account account, Profile profile, RegisteredDevice device,
                                      LoginRequest request, Instant now) {
        account.recordLoginSuccess();

        boolean isStudent = account.getRole() == AccountRole.STUDENT;
        if (isStudent) {
            authSessionRepository.findByAccountIdAndRevokedAtIsNull(account.getAccountId())
                    .forEach(old -> old.revoke(SessionRevokedReason.LOGIN_ELSEWHERE, now));
        }

        String sessionToken = SessionTokens.newToken();
        // Web だけ。セッションIDから作るので、A-03 で Cookie のセッションIDから同じ値を作り直して返せる
        String csrfToken = (request.client() == SessionClient.WEB) ? SessionTokens.csrfTokenFor(sessionToken) : null;
        // 端末が未登録の学生だけ、送られた端末識別情報を A-05 のために覚えておく
        String pendingDeviceIdentifier = (isStudent && device == null) ? request.deviceIdentifier() : null;

        AuthSession session = AuthSession.create(
                SessionTokens.hash(sessionToken),
                account.getAccountId(),
                request.client(),
                device == null ? null : device.getRegisteredDeviceId(),
                pendingDeviceIdentifier,
                csrfToken == null ? null : SessionTokens.hash(csrfToken),
                now);
        authSessionRepository.save(session);

        NextAction nextAction = NextAction.decide(account.isMustChangePassword(), isStudent, device != null);
        LoginResponse response = toResponse(
                request.client() == SessionClient.APP ? sessionToken : null,
                csrfToken,
                session.getExpiresAt(),
                nextAction,
                account,
                profile,
                device);
        return new LoginResult(sessionToken, response);
    }

    /**
     * A-02 ログアウト（api.md 9.4）。今のセッションだけを LOGOUT で失効させる。
     * 既に失効した・期限切れのセッション、セッションIDがないときは、何もせずに終わる（エラーにしない。204 を返すため）。
     * 使えるセッションのときは、Web の CSRF トークンを確かめる（合わなければ CSRF_INVALID。api.md 9.1）。
     *
     * @param request HTTP リクエスト
     */
    @Transactional
    public void logout(HttpServletRequest request) {
        Instant now = Instant.now(clock);
        AuthSession session = sessionAuthenticator.findActiveSession(request, now).orElse(null);
        if (session == null) {
            return;
        }
        sessionAuthenticator.verifyCsrfIfRequired(session, request);
        session.revoke(SessionRevokedReason.LOGOUT, now);
    }

    /**
     * A-03 ログイン状態の取得（api.md 9.5）。応答は A-01 と同じ形で、sessionToken は返さない。
     * セッションの検証と有効期限の延長は AuthInterceptor（SessionAuthenticator）で済んでいる。
     *
     * @param auth         ログイン中の利用者
     * @param sessionToken Web のときは Cookie のセッションID本体（CSRF トークンを作り直すため）。アプリは null
     * @return ログイン状態
     */
    @Transactional(readOnly = true)
    public LoginResponse currentSession(AuthContext auth, String sessionToken) {
        AuthSession session = authSessionRepository.findById(auth.authSessionId())
                // AuthInterceptor が確かめた直後なので、ないのはデータの不整合
                .orElseThrow(() -> new IllegalStateException(
                        "セッションがありません: authSessionId=" + auth.authSessionId()));
        Account account = accountRepository.findById(auth.accountId())
                .orElseThrow(() -> new IllegalStateException(
                        "アカウントがありません: accountId=" + auth.accountId()));
        Profile profile = findProfile(account);
        RegisteredDevice device = auth.registeredDeviceId() == null ? null
                : registeredDeviceRepository.findById(auth.registeredDeviceId())
                        .filter(d -> d.getDeletedAt() == null)
                        .orElse(null);
        String csrfToken = (auth.client() == SessionClient.WEB && sessionToken != null)
                ? SessionTokens.csrfTokenFor(sessionToken) : null;
        return toResponse(null, csrfToken, session.getExpiresAt(), auth.nextAction(), account, profile, device);
    }

    /**
     * A-04 パスワード変更（api.md 9.6）。次の順に確かめる（api.md に検証順序の表はないので A-01 にそろえた）。
     * 1. ボディの形（通常の変更で currentPassword がない）→ BAD_REQUEST
     * 2. 通常の変更：ログインが止められていないか → LOGIN_LOCKED
     * 3. 通常の変更：今のパスワード → CURRENT_PASSWORD_INCORRECT（A-01 と同じ失敗回数に数える）
     * 4. 新しいパスワードの条件 → PASSWORD_POLICY_VIOLATION（details に理由）
     * 5. 保存：password_hash・must_change_password = FALSE・失敗の数え方の3列、全セッションの失効（PASSWORD_CHANGED）、audit_logs
     * 仮パスワードのまま（CHANGE_PASSWORD）のときは、今のパスワードを求めない（2・3 をしない。BR-063）。
     * 失敗の回数（手順3）はエラーを返しても保存したいので、ApiException ではロールバックしない
     * （手順3より後で失敗したときは、まだ何も変えていない）。
     *
     * @param auth ログイン中の利用者
     * @param body リクエストボディ
     */
    @Transactional(noRollbackFor = ApiException.class)
    public void changePassword(AuthContext auth, ChangePasswordRequest body) {
        Instant now = Instant.now(clock);
        boolean initialSetting = auth.nextAction() == NextAction.CHANGE_PASSWORD;

        // 1. ボディの形（newPassword がないのは @Valid 済み）
        if (!initialSetting && (body.currentPassword() == null || body.currentPassword().isEmpty())) {
            throw new ApiException(ErrorCode.BAD_REQUEST, ErrorCode.BAD_REQUEST.getMessage(),
                    List.of(new ErrorResponse.FieldError("currentPassword", "必須です")));
        }

        Account account = accountRepository.findById(auth.accountId())
                // AuthInterceptor が確かめた直後なので、ないのはデータの不整合
                .orElseThrow(() -> new IllegalStateException(
                        "アカウントがありません: accountId=" + auth.accountId()));

        if (!initialSetting) {
            // 2. ログインが止められていないか
            if (account.isLockedAt(now)) {
                throw new ApiException(ErrorCode.LOGIN_LOCKED, ErrorCode.LOGIN_LOCKED.getMessage(),
                        Map.of("lockedUntil", account.getLockedUntil()));
            }
            // 3. 今のパスワード
            if (!passwordMatches(body.currentPassword(), account.getPasswordHash())) {
                account.recordLoginFailure(now);
                throw new ApiException(ErrorCode.CURRENT_PASSWORD_INCORRECT);
            }
        }

        // 4. 新しいパスワードの条件
        validatePasswordPolicy(account, body.newPassword());

        // 5. 保存
        account.changePassword(passwordEncoder.encode(body.newPassword()));
        authSessionRepository.findByAccountIdAndRevokedAtIsNull(account.getAccountId())
                .forEach(s -> s.revoke(SessionRevokedReason.PASSWORD_CHANGED, now));
        // 変更した事実だけを残す。パスワード（ハッシュも）は記録しない（NFR-010）
        auditLogRepository.save(AuditLog.byUser(
                account.getAccountId(), AUDIT_TARGET_ACCOUNT, account.getAccountId(), AUDIT_ACTION_PASSWORD_CHANGE,
                null, null, null, null, now));
    }

    /**
     * パスワードがハッシュと合うかを返す。
     * bcrypt は72バイトまでしか扱えないので、それより長いものは確かめずに「合わない」とする（正しいパスワードにはなりえない）。
     *
     * @param password     確かめるパスワード
     * @param passwordHash 保存されている bcrypt のハッシュ
     * @return 合えば true
     */
    private boolean passwordMatches(String password, String passwordHash) {
        if (password.getBytes(StandardCharsets.UTF_8).length > BCRYPT_MAX_BYTES) {
            return false;
        }
        return passwordEncoder.matches(password, passwordHash);
    }

    /**
     * 新しいパスワードが条件（api.md 9.6）に合うかを確かめる。合わなければ PASSWORD_POLICY_VIOLATION にし、
     * 合わなかった条件をすべて details（field = newPassword）に入れる。
     * 条件：8〜64文字、英字と数字を両方含む、ログインIDと同じものは不可、今のパスワードと同じものは不可。
     * bcrypt が扱える72バイトを超えるもの（全角文字を多く含むとき）も、保存できないので条件外にする。
     *
     * @param account     アカウント（ログインIDと今のパスワードのハッシュを使う）
     * @param newPassword 新しいパスワード
     */
    private void validatePasswordPolicy(Account account, String newPassword) {
        List<ErrorResponse.FieldError> reasons = new ArrayList<>();
        int length = newPassword.codePointCount(0, newPassword.length());
        boolean tooLongForHash = newPassword.getBytes(StandardCharsets.UTF_8).length > BCRYPT_MAX_BYTES;

        if (length < PASSWORD_MIN_LENGTH || length > PASSWORD_MAX_LENGTH) {
            reasons.add(new ErrorResponse.FieldError(NEW_PASSWORD_FIELD, "8〜64文字で入力してください"));
        } else if (tooLongForHash) {
            reasons.add(new ErrorResponse.FieldError(NEW_PASSWORD_FIELD, "長すぎます。全角文字を減らしてください"));
        }
        if (!HAS_LETTER.matcher(newPassword).find() || !HAS_DIGIT.matcher(newPassword).find()) {
            reasons.add(new ErrorResponse.FieldError(NEW_PASSWORD_FIELD, "英字と数字を両方含めてください"));
        }
        if (newPassword.equalsIgnoreCase(account.getLoginId())) {
            reasons.add(new ErrorResponse.FieldError(NEW_PASSWORD_FIELD, "ログインIDと同じものは使えません"));
        }
        if (!tooLongForHash && passwordEncoder.matches(newPassword, account.getPasswordHash())) {
            reasons.add(new ErrorResponse.FieldError(NEW_PASSWORD_FIELD, "今のパスワードと同じものは使えません"));
        }

        if (!reasons.isEmpty()) {
            throw new ApiException(ErrorCode.PASSWORD_POLICY_VIOLATION,
                    ErrorCode.PASSWORD_POLICY_VIOLATION.getMessage(), reasons);
        }
    }

    /**
     * A-05 端末登録（api.md 9.7）。次の順に確かめる（api.md に検証順序の表はないので、ここで決めた順）。
     * 1. 学生か → FORBIDDEN
     * 2. 二度押しで、このセッションで既に登録済みか → エラーにせず同じ応答を返す
     * 3. 端末登録が必要な状態か（nextAction = REGISTER_DEVICE で、登録待ちの端末識別情報があり、有効な登録端末がない）
     *    → DEVICE_REGISTRATION_NOT_ALLOWED
     * 4. 同じ端末が他の学生の有効な登録端末か → DEVICE_ALREADY_REGISTERED
     * 5. 保存（1つのトランザクション）：registered_devices の作成、今のセッションへの紐付け、
     *    承認済みの端末変更申請の完了（new_device_id・new_device_registered_at）、audit_logs
     *
     * @param auth ログイン中の利用者
     * @return A-03 と同じ形の応答（nextAction = NONE）
     */
    @Transactional
    public LoginResponse registerDevice(AuthContext auth) {
        Instant now = Instant.now(clock);

        // 1. 学生か
        auth.requireRole(AccountRole.STUDENT);

        AuthSession session = authSessionRepository.findById(auth.authSessionId())
                .orElseThrow(() -> new IllegalStateException(
                        "セッションがありません: authSessionId=" + auth.authSessionId()));
        Account account = accountRepository.findById(auth.accountId())
                .orElseThrow(() -> new IllegalStateException(
                        "アカウントがありません: accountId=" + auth.accountId()));
        Student student = studentRepository.findByAccountId(account.getAccountId())
                .orElseThrow(() -> new IllegalStateException(
                        "プロフィールがありません: accountId=" + account.getAccountId()));
        String identifier = session.getPendingDeviceIdentifier();

        // 2. 二度押し：このセッションの A-05 で登録した端末がまだ有効なら、同じ応答を返す
        RegisteredDevice alreadyRegistered = findDeviceRegisteredInThisSession(session);
        if (alreadyRegistered != null) {
            return toDeviceRegisteredResponse(session, account, student, alreadyRegistered);
        }

        // 3. 端末登録が必要な状態か
        if (auth.nextAction() != NextAction.REGISTER_DEVICE
                || identifier == null || identifier.isBlank()
                || registeredDeviceRepository.findByStudentIdAndDeletedAtIsNull(student.getStudentId()).isPresent()) {
            throw new ApiException(ErrorCode.DEVICE_REGISTRATION_NOT_ALLOWED);
        }

        // 4. 同じ端末が他の学生の有効な登録端末か（学生と有効端末は1対1。Q-12）
        if (registeredDeviceRepository.existsByDeviceIdentifierAndDeletedAtIsNull(identifier)) {
            throw new ApiException(ErrorCode.DEVICE_ALREADY_REGISTERED);
        }

        // 5. 保存
        RegisteredDevice device = saveNewDevice(student.getStudentId(), identifier, now);
        session.attachDevice(device.getRegisteredDeviceId());

        DeviceChangeRequest changeRequest = deviceChangeRequestRepository
                .findByStudentIdAndReviewResultAndNewDeviceRegisteredAtIsNull(
                        student.getStudentId(), ReviewStatus.APPROVED)
                .orElse(null);
        if (changeRequest != null) {
            changeRequest.completeWithNewDevice(device.getRegisteredDeviceId(), now);
        }

        Map<String, Object> valueAfter = new LinkedHashMap<>();
        valueAfter.put("studentId", student.getStudentId());
        valueAfter.put("registeredDeviceId", device.getRegisteredDeviceId());
        valueAfter.put("usageStatus", device.getUsageStatus().name());
        valueAfter.put("deviceChangeRequestId",
                changeRequest == null ? null : changeRequest.getDeviceChangeRequestId());
        auditLogRepository.save(AuditLog.byUser(
                account.getAccountId(), AUDIT_TARGET_DEVICE, device.getRegisteredDeviceId(),
                AUDIT_ACTION_DEVICE_REGISTER, null, valueAfter, null,
                changeRequest == null ? null : changeRequest.getDeviceChangeRequestId(), now));

        return toDeviceRegisteredResponse(session, account, student, device);
    }

    /**
     * このセッションの A-05 で登録した端末を探す（二度押しの判定）。
     * A-05 はセッションに登録待ちの端末識別情報（pending_device_identifier）を残したまま端末を紐付けるので、
     * 「両方が入っていて、紐付いた端末がまだ有効で、識別情報が同じ」なら、このセッションで登録済みとみなす
     * （A-01 で登録済みの端末と一致したセッションは、pending_device_identifier が NULL）。
     *
     * @param session 今のセッション
     * @return このセッションで登録した有効な端末。なければ null
     */
    private RegisteredDevice findDeviceRegisteredInThisSession(AuthSession session) {
        if (session.getPendingDeviceIdentifier() == null || session.getRegisteredDeviceId() == null) {
            return null;
        }
        return registeredDeviceRepository.findById(session.getRegisteredDeviceId())
                .filter(d -> d.getDeletedAt() == null)
                .filter(d -> d.getDeviceIdentifier().equals(session.getPendingDeviceIdentifier()))
                .orElse(null);
    }

    /**
     * 登録端末を INSERT する。部分UNIQUE（db.md 7.1）に同時の登録で当たったときは業務エラーにする。
     * 端末識別情報の重複（他の学生が同時に登録した）は DEVICE_ALREADY_REGISTERED、
     * 学生の有効端末の重複（同じ学生の同時の二重送信）は DEVICE_REGISTRATION_NOT_ALLOWED。
     *
     * @param studentId  学生ID
     * @param identifier 端末識別情報
     * @param now        登録した時刻
     * @return 保存した登録端末
     */
    private RegisteredDevice saveNewDevice(Long studentId, String identifier, Instant now) {
        try {
            return registeredDeviceRepository.saveAndFlush(RegisteredDevice.register(studentId, identifier, now));
        } catch (DataIntegrityViolationException e) {
            String constraint = violatedConstraintName(e);
            if (UQ_ACTIVE_DEVICE_IDENTIFIER.equals(constraint)) {
                throw new ApiException(ErrorCode.DEVICE_ALREADY_REGISTERED);
            }
            if (UQ_ACTIVE_DEVICE_STUDENT.equals(constraint)) {
                throw new ApiException(ErrorCode.DEVICE_REGISTRATION_NOT_ALLOWED);
            }
            throw e;
        }
    }

    /**
     * 一意制約の違反から、違反した制約（索引）の名前を取り出す。
     *
     * @param e 一意制約の違反
     * @return 制約の名前。分からなければ null
     */
    private static String violatedConstraintName(DataIntegrityViolationException e) {
        for (Throwable t = e; t != null; t = t.getCause()) {
            if (t instanceof ConstraintViolationException cve) {
                return cve.getConstraintName();
            }
        }
        return null;
    }

    /**
     * A-05 の応答（A-03 と同じ形。nextAction = NONE）を作る。学生はアプリだけなので csrfToken は返さない。
     *
     * @param session 今のセッション
     * @param account アカウント
     * @param student 学生
     * @param device  登録した端末
     * @return 応答
     */
    private LoginResponse toDeviceRegisteredResponse(AuthSession session, Account account, Student student,
                                                     RegisteredDevice device) {
        NextAction nextAction = NextAction.decide(account.isMustChangePassword(), true, true);
        return toResponse(null, null, session.getExpiresAt(), nextAction, account, student, device);
    }

    /**
     * アカウントのプロフィールを返す（A-01・A-03）。在籍・在職かどうかは見ない。
     * 学生・先生・管理者なのにプロフィールの行がないのはデータの不整合（SERVER_ERROR にしてログに残す）。
     *
     * @param account アカウント
     * @return プロフィール。システム管理者は null
     */
    private Profile findProfile(Account account) {
        ProfileRepository<? extends Profile> repository = profileRepositoryFor(account.getRole());
        if (repository == null) {
            return null;
        }
        return repository.findByAccountId(account.getAccountId())
                .orElseThrow(() -> new IllegalStateException(
                        "プロフィールがありません: accountId=" + account.getAccountId()));
    }

    /**
     * A-01・A-03 の応答を作る（api.md 9.3・9.5。同じ形）。
     *
     * @param sessionToken アプリの A-01 だけ。それ以外は null
     * @param csrfToken    Web だけ。アプリは null
     * @param expiresAt    今の有効期限
     * @param nextAction   次に何をするか
     * @param account      アカウント
     * @param profile      プロフィール（システム管理者は null）
     * @param device       学生の登録端末（なければ null）
     * @return 応答
     */
    private LoginResponse toResponse(String sessionToken, String csrfToken, Instant expiresAt,
                                     NextAction nextAction, Account account, Profile profile,
                                     RegisteredDevice device) {
        return new LoginResponse(
                sessionToken,
                csrfToken,
                expiresAt,
                nextAction,
                codeLabelService.label("next_action", nextAction),
                toUser(account, profile),
                toDevice(device));
    }

    /**
     * 応答の user を作る。
     *
     * @param account アカウント
     * @param profile プロフィール（システム管理者は null。そのとき氏名は null）
     * @return 応答の user
     */
    private LoginResponse.User toUser(Account account, Profile profile) {
        return new LoginResponse.User(
                account.getAccountId(),
                account.getLoginId(),
                account.getRole(),
                codeLabelService.label("account_role", account.getRole()),
                profile == null ? null : profile.getLastName(),
                profile == null ? null : profile.getFirstName());
    }

    /**
     * 応答の device を作る。
     *
     * @param device 一致した登録端末（学生で登録済みのときだけ）
     * @return 応答の device。端末がなければ null
     */
    private LoginResponse.Device toDevice(RegisteredDevice device) {
        if (device == null) {
            return null;
        }
        return new LoginResponse.Device(
                device.getUsageStatus(),
                codeLabelService.label("device_usage_status", device.getUsageStatus()));
    }
}
