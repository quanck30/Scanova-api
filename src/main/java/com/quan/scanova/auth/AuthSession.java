package com.quan.scanova.auth;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Duration;
import java.time.Instant;

/*
      ファイル名：AuthSession
      作成日：2026/12/03
      作成者：ディンビンクアン
 */
// 認証セッション（auth_sessions。db.md 4.2・api.md 9.2）。getter は Lombok の @Getter で作る
// DB にはセッションID本体を持たず、SHA-256 のハッシュだけを主キーに持つ
@Getter
@Entity
@Table(name = "auth_sessions")
public class AuthSession {

    // 有効期限（api.md 9.2）：アプリは最後に使ってから30日。Web は最後に使ってから2時間、ただしログインから最長12時間
    private static final Duration APP_IDLE_TIMEOUT = Duration.ofDays(30);
    private static final Duration WEB_IDLE_TIMEOUT = Duration.ofHours(2);
    private static final Duration WEB_MAX_LIFETIME = Duration.ofHours(12);

    // セッションIDの SHA-256（16進数64文字）
    @Id
    @Column(name = "auth_session_id")
    private String authSessionId;

    @Column(name = "account_id", nullable = false)
    private Long accountId;

    // 学生で、登録端末と一致したときだけ入る
    @Column(name = "registered_device_id")
    private Long registeredDeviceId;

    @Column(name = "issued_at", nullable = false)
    private Instant issuedAt;

    @Column(name = "expires_at", nullable = false)
    private Instant expiresAt;

    @Column(name = "revoked_at")
    private Instant revokedAt;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.NAMED_ENUM)
    @Column(name = "revoked_reason")
    private SessionRevokedReason revokedReason;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.NAMED_ENUM)
    @Column(name = "client", nullable = false)
    private SessionClient client;

    @Column(name = "last_used_at", nullable = false)
    private Instant lastUsedAt;

    // 学生が端末未登録のとき、A-01 で送った端末識別情報。A-05 でこの値を登録する
    @Column(name = "pending_device_identifier")
    private String pendingDeviceIdentifier;

    // Web だけ。CSRF トークンの SHA-256
    @Column(name = "csrf_token_hash")
    private String csrfTokenHash;

    /**
     * JPA が使うコンストラクタ。
     */
    protected AuthSession() {}

    /**
     * ログイン（A-01）で新しいセッションを作る。
     *
     * @param sessionIdHash           セッションIDの SHA-256
     * @param accountId               ログインしたアカウント
     * @param client                  利用元（APP・WEB）
     * @param registeredDeviceId      一致した登録端末（学生で端末が登録済みのときだけ。それ以外は null）
     * @param pendingDeviceIdentifier 登録待ちの端末識別情報（学生で端末が未登録のときだけ。それ以外は null）
     * @param csrfTokenHash           CSRF トークンの SHA-256（Web だけ。アプリは null）
     * @param now                     ログインした時刻
     * @return 保存前のセッション
     */
    public static AuthSession create(String sessionIdHash, Long accountId, SessionClient client,
                                     Long registeredDeviceId, String pendingDeviceIdentifier,
                                     String csrfTokenHash, Instant now) {
        AuthSession session = new AuthSession();
        session.authSessionId = sessionIdHash;
        session.accountId = accountId;
        session.client = client;
        session.registeredDeviceId = registeredDeviceId;
        session.pendingDeviceIdentifier = pendingDeviceIdentifier;
        session.csrfTokenHash = csrfTokenHash;
        session.issuedAt = now;
        session.touch(now);
        return session;
    }

    /**
     * 指定した時刻にこのセッションが使えるかを返す。
     *
     * @param now 今の時刻
     * @return 失効しておらず、有効期限が過ぎていなければ true
     */
    public boolean isActiveAt(Instant now) {
        return revokedAt == null && expiresAt.isAfter(now);
    }

    /**
     * セッションを使ったことを記録し、有効期限を延ばす（API を呼ぶたびに延びる。api.md 9.2・9.5）。
     * Web はログインから12時間を超えては延ばさない。
     *
     * @param now 使った時刻
     */
    public void touch(Instant now) {
        lastUsedAt = now;
        if (client == SessionClient.APP) {
            expiresAt = now.plus(APP_IDLE_TIMEOUT);
        } else {
            Instant idleLimit = now.plus(WEB_IDLE_TIMEOUT);
            Instant maxLimit = issuedAt.plus(WEB_MAX_LIFETIME);
            expiresAt = idleLimit.isBefore(maxLimit) ? idleLimit : maxLimit;
        }
    }

    /**
     * 端末登録（A-05）で登録した端末をこのセッションに紐付ける（以後の QR 読取で端末を確かめるため。BR-068）。
     * pending_device_identifier は消さずに残す。「このセッションで A-05 を済ませた」ことの印に使う（二度押しの判定）。
     *
     * @param registeredDeviceId 登録した端末
     */
    public void attachDevice(Long registeredDeviceId) {
        this.registeredDeviceId = registeredDeviceId;
    }

    /**
     * セッションを失効させる。行は消さず、失効の日時と理由を残す。
     *
     * @param reason 失効理由
     * @param now    失効させた時刻
     */
    public void revoke(SessionRevokedReason reason, Instant now) {
        revokedAt = now;
        revokedReason = reason;
    }
}
