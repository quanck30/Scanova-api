package com.quan.scanova.qr;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.math.BigDecimal;
import java.time.Instant;

/*
      ファイル名：QrSession
      作成日：2026/12/10
      作成者：ディンビンクアン
 */
// QR 発行セッション（qr_sessions。db.md 6.2）。授業回ごとに ACTIVE は最大1件（部分UNIQUE）
// 今の QR の内容そのもの（current_token）だけを持ち、更新のたびに上書きする（過去の QR は持たない。BR-013）
@Getter
@Entity
@Table(name = "qr_sessions")
public class QrSession {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "qr_session_id")
    private Long qrSessionId;

    @Column(name = "lesson_session_id", nullable = false)
    private Long lessonSessionId;

    // 担当先生、または代理発行した管理者（BR-007）
    @Column(name = "issuer_account_id", nullable = false)
    private Long issuerAccountId;

    @Column(name = "started_at", nullable = false)
    private Instant startedAt;

    @Column(name = "ended_at")
    private Instant endedAt;

    // 発行開始時の発行者の位置。セッションの間は変えない（BR-018）
    @Column(name = "base_latitude", nullable = false)
    private BigDecimal baseLatitude;

    @Column(name = "base_longitude", nullable = false)
    private BigDecimal baseLongitude;

    // 例：scanova:v1:q7ZpX2kTn3vB9sWm4LrE0a。受付終了で NULL
    @Column(name = "current_token")
    private String currentToken;

    // 手動再発行の30秒ルールと180秒の自動更新の起点（BR-015・BR-016）
    @Column(name = "current_issued_at")
    private Instant currentIssuedAt;

    // 発行から180秒。ただし授業開始21分後で打ち切る（BR-012・BR-019）
    @Column(name = "current_expires_at")
    private Instant currentExpiresAt;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.NAMED_ENUM)
    @Column(name = "status", nullable = false)
    private QrSessionStatus status;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    /**
     * JPA が使うコンストラクタ。
     */
    protected QrSession() {}

    /**
     * 発行開始（C-01）で新しい発行セッションを作る。最初の QR も一緒に持たせる。
     *
     * @param lessonSessionId 授業回ID
     * @param issuerAccountId 発行者のアカウントID
     * @param baseLatitude    発行者の緯度
     * @param baseLongitude   発行者の経度
     * @param token           最初の QR の内容
     * @param now             発行を始めた時刻
     * @param expiresAt       最初の QR の有効期限
     * @return 保存前の発行セッション（ACTIVE）
     */
    public static QrSession start(Long lessonSessionId, Long issuerAccountId,
                                  BigDecimal baseLatitude, BigDecimal baseLongitude,
                                  String token, Instant now, Instant expiresAt) {
        QrSession session = new QrSession();
        session.lessonSessionId = lessonSessionId;
        session.issuerAccountId = issuerAccountId;
        session.startedAt = now;
        session.baseLatitude = baseLatitude;
        session.baseLongitude = baseLongitude;
        session.currentToken = token;
        session.currentIssuedAt = now;
        session.currentExpiresAt = expiresAt;
        session.status = QrSessionStatus.ACTIVE;
        session.createdAt = now;
        return session;
    }

    /**
     * QR を新しくする（180秒ごとの自動更新・手動再発行）。旧 QR はこの時点で無効になる（BR-013・BR-016）。
     *
     * @param token     新しい QR の内容
     * @param issuedAt  新しい QR を作った時刻
     * @param expiresAt 新しい QR の有効期限
     */
    public void renew(String token, Instant issuedAt, Instant expiresAt) {
        currentToken = token;
        currentIssuedAt = issuedAt;
        currentExpiresAt = expiresAt;
    }

    /**
     * 受付終了で発行セッションを終える。QR を消し、ENDED にする（db.md 6.2）。
     *
     * @param endedAt 終えた時刻（授業開始21分後）
     */
    public void end(Instant endedAt) {
        status = QrSessionStatus.ENDED;
        this.endedAt = endedAt;
        currentToken = null;
        currentExpiresAt = null;
    }

    /**
     * 発行中かを返す。
     *
     * @return ACTIVE なら true
     */
    public boolean isActive() {
        return status == QrSessionStatus.ACTIVE;
    }
}
