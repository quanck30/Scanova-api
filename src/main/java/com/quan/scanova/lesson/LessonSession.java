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
// 出席・遅刻の境目は、ここで start_at から求める。受付の時刻・受付状態は ReceptionWindow で求める
@Getter
@Entity
@Table(name = "lesson_sessions")
public class LessonSession {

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

    // 受付の時刻処理（ReceptionJob）が書く。自動欠席と I-02 の絞り込みに使う。画面に返す受付状態は ReceptionWindow で求める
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
}
