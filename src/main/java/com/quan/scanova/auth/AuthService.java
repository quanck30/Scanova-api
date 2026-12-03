package com.quan.scanova.auth;

import com.quan.scanova.account.Account;
import com.quan.scanova.account.AccountRepository;
import com.quan.scanova.account.AccountRole;
import com.quan.scanova.account.AccountStatus;
import com.quan.scanova.admin.AdminRepository;
import com.quan.scanova.common.Profile;
import com.quan.scanova.common.ProfileRepository;
import com.quan.scanova.common.ReviewStatus;
import com.quan.scanova.common.error.ApiException;
import com.quan.scanova.common.error.ErrorCode;
import com.quan.scanova.common.error.ErrorResponse;
import com.quan.scanova.common.label.CodeLabelService;
import com.quan.scanova.device.DeviceChangeRequestRepository;
import com.quan.scanova.device.RegisteredDevice;
import com.quan.scanova.device.RegisteredDeviceRepository;
import com.quan.scanova.student.Student;
import com.quan.scanova.student.StudentRepository;
import com.quan.scanova.teacher.TeacherRepository;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.List;
import java.util.Map;

/*
      ファイル名：AuthService
      作成日：2026/12/03
      作成者：ディンビンクアン
 */
// A 認証・アカウント（api.md 9）。今は A-01 ログインだけ
@Service
public class AuthService {

    // bcrypt が扱えるパスワードの長さの上限（バイト）。これを超えると Spring Security は例外を投げる
    private static final int BCRYPT_MAX_BYTES = 72;

    private final AccountRepository accountRepository;
    private final AuthSessionRepository authSessionRepository;
    private final StudentRepository studentRepository;
    private final TeacherRepository teacherRepository;
    private final AdminRepository adminRepository;
    private final RegisteredDeviceRepository registeredDeviceRepository;
    private final DeviceChangeRequestRepository deviceChangeRequestRepository;
    private final CodeLabelService codeLabelService;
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
     */
    public AuthService(AccountRepository accountRepository,
                       AuthSessionRepository authSessionRepository,
                       StudentRepository studentRepository,
                       TeacherRepository teacherRepository,
                       AdminRepository adminRepository,
                       RegisteredDeviceRepository registeredDeviceRepository,
                       DeviceChangeRequestRepository deviceChangeRequestRepository,
                       CodeLabelService codeLabelService) {
        this.accountRepository = accountRepository;
        this.authSessionRepository = authSessionRepository;
        this.studentRepository = studentRepository;
        this.teacherRepository = teacherRepository;
        this.adminRepository = adminRepository;
        this.registeredDeviceRepository = registeredDeviceRepository;
        this.deviceChangeRequestRepository = deviceChangeRequestRepository;
        this.codeLabelService = codeLabelService;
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
        Instant now = Instant.now();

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
        ProfileRepository<? extends Profile> repository = profileRepositoryFor(account.getRole());
        if (repository == null) {
            return null;
        }
        Profile profile = repository.findByAccountId(account.getAccountId())
                // 学生・先生・管理者なのにプロフィールの行がないのはデータの不整合（SERVER_ERROR にしてログに残す）
                .orElseThrow(() -> new IllegalStateException(
                        "プロフィールがありません: accountId=" + account.getAccountId()));
        if (!profile.isLoginAllowed()) {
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
        String csrfToken = (request.client() == SessionClient.WEB) ? SessionTokens.newToken() : null;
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

        NextAction nextAction = decideNextAction(account, isStudent, device);
        LoginResponse response = new LoginResponse(
                request.client() == SessionClient.APP ? sessionToken : null,
                csrfToken,
                session.getExpiresAt(),
                nextAction,
                codeLabelService.label("next_action", nextAction),
                toUser(account, profile),
                toDevice(device));
        return new LoginResult(sessionToken, response);
    }

    /**
     * 次に何をするかを決める（api.md 9.2）。仮パスワードの変更が、端末登録より先。
     *
     * @param account   アカウント
     * @param isStudent 学生か
     * @param device    一致した登録端末（なければ null）
     * @return nextAction
     */
    private NextAction decideNextAction(Account account, boolean isStudent, RegisteredDevice device) {
        if (account.isMustChangePassword()) {
            return NextAction.CHANGE_PASSWORD;
        }
        if (isStudent && device == null) {
            return NextAction.REGISTER_DEVICE;
        }
        return NextAction.NONE;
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
