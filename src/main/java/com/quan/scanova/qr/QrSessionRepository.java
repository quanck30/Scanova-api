package com.quan.scanova.qr;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;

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
}
