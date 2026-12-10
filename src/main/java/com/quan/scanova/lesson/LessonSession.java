package com.quan.scanova.lesson;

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
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

/*
      ファイル名：LessonSession
      作成日：2026/12/10
      作成者：ディンビンクアン
 */
// 授業回（lesson_sessions。db.md 5.6）。ある日の1コマ
// 受付の時刻（開始20分前〜開始21分後）と出席・遅刻の境目は、ここで start_at から求める
@Getter
@Entity
@Table(name = "lesson_sessions")
public class LessonSession {

    // QR の発行・読取ができるのは授業開始20分前から（BR-011・BR-020）
    private static final Duration RECEPTION_OPENS_BEFORE_START = Duration.ofMinutes(20);
    // 授業開始21分後に受付を終える（BR-019・BR-020）
    private static final Duration RECEPTION_CLOSES_AFTER_START = Duration.ofMinutes(21);

    @Id
    @Column(name = "lesson_session_id")
    private Long lessonSessionId;

    @Column(name = "course_id", nullable = false)
    private Long courseId;

    // 日本時間の暦日
    @Column(name = "session_date", nullable = false)
    private LocalDate sessionDate;

    @Column(name = "period_no", nullable = false)
    private Short periodNo;

    // 生成時の時間割のスナップショット（BR-086）
    @Column(name = "start_at", nullable = false)
    private Instant startAt;

    @Column(name = "end_at", nullable = false)
    private Instant endAt;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.NAMED_ENUM)
    @Column(name = "reception_status", nullable = false)
    private ReceptionStatus receptionStatus;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    /**
     * JPA が使うコンストラクタ（授業回の作成は H-25・H-26 を作るときに足す）。
     */
    protected LessonSession() {}

    /**
     * 受付が始まる時刻（授業開始20分前）を返す。
     *
     * @return QR の発行・読取ができるようになる時刻
     */
    public Instant receptionOpensAt() {
        return startAt.minus(RECEPTION_OPENS_BEFORE_START);
    }

    /**
     * 受付が終わる時刻（授業開始21分後）を返す。この時刻ちょうどからは受付終了。
     *
     * @return 受付終了の時刻
     */
    public Instant receptionClosesAt() {
        return startAt.plus(RECEPTION_CLOSES_AFTER_START);
    }

    /**
     * 指定した時刻が受付開始より前かを返す。
     *
     * @param now 判定する時刻（サーバーの時刻）
     * @return 授業開始20分前より前なら true
     */
    public boolean isBeforeReception(Instant now) {
        return now.isBefore(receptionOpensAt());
    }

    /**
     * 指定した時刻が受付終了後かを返す。
     *
     * @param now 判定する時刻（サーバーの時刻）
     * @return 授業開始21分後かそれより後なら true
     */
    public boolean isReceptionClosedAt(Instant now) {
        return !now.isBefore(receptionClosesAt());
    }

    /**
     * 指定した時刻の受付状態を、時刻から求めて返す（開始20分前から OPEN、開始21分後から CLOSED。db.md 5.6）。
     * 受付終了の時刻処理がまだないため、DB の reception_status は C-01・C-02 が呼ばれるまで変わらない。
     * 画面に出す受付状態はこちらを使う。
     *
     * @param now 判定する時刻（サーバーの時刻）
     * @return その時刻の受付状態
     */
    public ReceptionStatus receptionStatusAt(Instant now) {
        if (isBeforeReception(now)) {
            return ReceptionStatus.NOT_STARTED;
        }
        return isReceptionClosedAt(now) ? ReceptionStatus.CLOSED : ReceptionStatus.OPEN;
    }

    /**
     * QR で登録した時刻が「出席」になるかを返す。
     * 授業開始時刻と同じ分のうちに受信していれば出席、それより後は遅刻（BR-022・BR-023。例：09:00開始なら 09:00:59 まで出席）。
     *
     * @param receivedAt サーバーがリクエストを受信した時刻（BR-021）
     * @return 出席なら true、遅刻なら false
     */
    public boolean isPresentAt(Instant receivedAt) {
        Instant lateFrom = startAt.truncatedTo(ChronoUnit.MINUTES).plus(Duration.ofMinutes(1));
        return receivedAt.isBefore(lateFrom);
    }

    /**
     * 受付状態を「受付中」にする（C-01 で発行を始めたとき）。
     *
     * @param now 今の時刻
     */
    public void openReception(Instant now) {
        receptionStatus = ReceptionStatus.OPEN;
        updatedAt = now;
    }

    /**
     * 受付状態を「受付終了」にする（授業開始21分後）。
     *
     * @param now 今の時刻
     */
    public void closeReception(Instant now) {
        receptionStatus = ReceptionStatus.CLOSED;
        updatedAt = now;
    }
}
