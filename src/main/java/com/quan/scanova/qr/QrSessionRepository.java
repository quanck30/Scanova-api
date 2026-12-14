package com.quan.scanova.qr;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

/*
      ファイル名：QrSessionRepository
      作成日：2026/12/10
      作成者：ディンビンクアン
 */
public interface QrSessionRepository extends JpaRepository<QrSession, Long> {

    /**
     * 読み取った QR の内容で、その QR を今表示している発行セッションを探す（B-01。db.md 6.2）。
     * 有効期限が過ぎていないかは呼び出し側で確かめる。
     *
     * @param currentToken 読み取った QR の内容そのもの
     * @param status       ACTIVE を渡す
     * @return 発行セッション。古い QR・不正な QR なら空
     */
    Optional<QrSession> findByCurrentTokenAndStatus(String currentToken, QrSessionStatus status);

    /**
     * 授業回の発行中のセッションを、行ロック（SELECT … FOR UPDATE）をかけて探す（C-01・C-02）。授業回ごとに ACTIVE は最大1件（部分UNIQUE）。
     * 読んだ後に QR の作り直し・終了をすることがあるので、同時に読んだ別の画面が別の QR を作らないよう、トランザクションの終わりまで待たせる。
     *
     * @param lessonSessionId 授業回ID
     * @param status          ACTIVE を渡す
     * @return 発行中のセッション。なければ空
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<QrSession> findByLessonSessionIdAndStatus(Long lessonSessionId, QrSessionStatus status);

    /**
     * 授業回のいちばん新しい発行セッションを探す（C-02 で受付終了後に ENDED のセッションを返すため）。
     *
     * @param lessonSessionId 授業回ID
     * @return いちばん新しい発行セッション。まだ発行していなければ空
     */
    Optional<QrSession> findFirstByLessonSessionIdOrderByStartedAtDesc(Long lessonSessionId);

    /**
     * 有効期限が指定の時刻までに切れる、発行中のセッションを返す（受付の時刻処理で QR を作り直すため）。
     *
     * @param status ACTIVE
     * @param limit  この時刻までに期限が切れるもの
     * @return 発行セッション
     */
    List<QrSession> findByStatusAndCurrentExpiresAtLessThanEqual(QrSessionStatus status, Instant limit);

    /**
     * QR を作り直す（180秒ごとの自動更新。BR-012・BR-013）。読んだときの QR のままの発行中のセッションだけを更新する。
     *
     * @param qrSessionId 発行セッションID
     * @param oldToken    読んだときの QR の内容
     * @param newToken    新しい QR の内容
     * @param issuedAt    新しい QR を作った時刻
     * @param expiresAt   新しい QR の有効期限
     * @return 更新した行の数（他で更新・終了されていれば0）
     */
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query(value = """
            UPDATE qr_sessions
               SET current_token = :newToken, current_issued_at = :issuedAt, current_expires_at = :expiresAt
             WHERE qr_session_id = :qrSessionId AND status = 'ACTIVE' AND current_token = :oldToken
            """, nativeQuery = true)
    int renew(@Param("qrSessionId") Long qrSessionId, @Param("oldToken") String oldToken,
              @Param("newToken") String newToken, @Param("issuedAt") Instant issuedAt,
              @Param("expiresAt") Instant expiresAt);

    /**
     * 受付終了で、その授業回の発行中のセッションを終える。QR を消し、ENDED にする（BR-019。db.md 6.2）。
     *
     * @param lessonSessionId 授業回ID
     * @param endedAt         終えた時刻（授業開始21分後）
     * @return 終えたセッションの数（0 か 1）
     */
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query(value = """
            UPDATE qr_sessions
               SET status = 'ENDED', ended_at = :endedAt, current_token = NULL, current_expires_at = NULL
             WHERE lesson_session_id = :lessonSessionId AND status = 'ACTIVE'
            """, nativeQuery = true)
    int endActive(@Param("lessonSessionId") Long lessonSessionId, @Param("endedAt") Instant endedAt);
}
