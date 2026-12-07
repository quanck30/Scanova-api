package com.quan.scanova.account;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Duration;
import java.time.Instant;

/*
      ファイル名：Account
      作成日：2026/12/03
      作成者：ディンビンクアン
 */
// アカウント（accounts。db.md 4.1）。getter は Lombok の @Getter で作る
@Getter
@Entity
@Table(name = "accounts")
public class Account {

    // ログイン失敗の制限：15分間に5回失敗すると15分間止める（api.md 9.3）
    private static final int MAX_FAILED_LOGINS = 5;
    private static final Duration FAILED_LOGIN_WINDOW = Duration.ofMinutes(15);
    private static final Duration LOCK_DURATION = Duration.ofMinutes(15);

    @Id
    @Column(name = "account_id")
    private Long accountId;

    @Column(name = "login_id", nullable = false)
    private String loginId;

    // bcrypt のハッシュ
    @Column(name = "password_hash", nullable = false)
    private String passwordHash;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.NAMED_ENUM)
    @Column(name = "role", nullable = false)
    private AccountRole role;

    @Column(name = "school_email")
    private String schoolEmail;

    // 管理者・システム管理者だけが DISABLED になる
    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.NAMED_ENUM)
    @Column(name = "status", nullable = false)
    private AccountStatus status;

    // 仮パスワードのままなら true
    @Column(name = "must_change_password", nullable = false)
    private boolean mustChangePassword;

    // ログイン失敗の数え方の3列は、下の recordLoginFailure・recordLoginSuccess だけで変える（getter も作らない）
    @Getter(AccessLevel.NONE)
    @Column(name = "failed_login_count", nullable = false)
    private short failedLoginCount;

    @Column(name = "locked_until")
    private Instant lockedUntil;

    @Getter(AccessLevel.NONE)
    @Column(name = "first_failed_at")
    private Instant firstFailedAt;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    /**
     * JPA が使うコンストラクタ（アカウントの作成は H-02・H-06・J-02 で作るときに足す）。
     */
    protected Account() {}

    /**
     * 指定した時刻にログインが止められているかを返す。
     *
     * @param now 今の時刻
     * @return locked_until がまだ過ぎていなければ true
     */
    public boolean isLockedAt(Instant now) {
        return lockedUntil != null && lockedUntil.isAfter(now);
    }

    /**
     * ログインの失敗を1回数える（api.md 9.3 の数え方）。
     * 数え始めの失敗が15分より前（またはない）なら1回目として数え直し、15分以内なら1回足す。
     * 5回になったら15分間止め、回数と数え始めの時刻を元に戻す。
     *
     * @param now 失敗した時刻
     */
    public void recordLoginFailure(Instant now) {
        if (firstFailedAt == null || firstFailedAt.isBefore(now.minus(FAILED_LOGIN_WINDOW))) {
            failedLoginCount = 1;
            firstFailedAt = now;
        } else {
            failedLoginCount++;
        }
        if (failedLoginCount >= MAX_FAILED_LOGINS) {
            lockedUntil = now.plus(LOCK_DURATION);
            failedLoginCount = 0;
            firstFailedAt = null;
        }
    }

    /**
     * ログインの成功で、失敗の数え方の3列を元に戻す。
     */
    public void recordLoginSuccess() {
        failedLoginCount = 0;
        firstFailedAt = null;
        lockedUntil = null;
    }

    /**
     * パスワードを変える（A-04。api.md 9.6）。仮パスワードではなくなり、失敗の数え方の3列も元に戻す。
     *
     * @param newPasswordHash 新しいパスワードの bcrypt ハッシュ
     */
    public void changePassword(String newPasswordHash) {
        passwordHash = newPasswordHash;
        mustChangePassword = false;
        recordLoginSuccess();
    }

    /**
     * 更新のたびに updated_at を今の時刻にする。
     */
    @PreUpdate
    void touchUpdatedAt() {
        updatedAt = Instant.now();
    }
}
