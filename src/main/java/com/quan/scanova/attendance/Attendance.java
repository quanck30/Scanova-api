package com.quan.scanova.attendance;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;

/*
      ファイル名：Attendance
      作成日：2026/12/10
      作成者：ディンビンクアン
 */
// 出席情報（attendances。db.md 6.1）。学生×授業回の1行で、授業回の生成時に「未登録」で作る
// 更新は既存の結果を上書きしない条件付き UPDATE で行う（AttendanceRepository。BR-076・BR-078）ため、ここに変更のメソッドは持たない
@Getter
@Entity
@Table(name = "attendances")
public class Attendance {

    @Id
    @Column(name = "attendance_id")
    private Long attendanceId;

    @Column(name = "student_id", nullable = false)
    private Long studentId;

    @Column(name = "lesson_session_id", nullable = false)
    private Long lessonSessionId;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.NAMED_ENUM)
    @Column(name = "attendance_status", nullable = false)
    private AttendanceStatus attendanceStatus;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.NAMED_ENUM)
    @Column(name = "record_source", nullable = false)
    private RecordSource recordSource;

    // サーバーが QR 読取のリクエストを受信した時刻（BR-021）。後の手動修正でも消さない
    @Column(name = "qr_registered_at")
    private Instant qrRegisteredAt;

    @Column(name = "first_recorded_at")
    private Instant firstRecordedAt;

    // 自動処理は NULL
    @Column(name = "last_updated_by")
    private Long lastUpdatedBy;

    // QR 発行位置からの距離（m）。学生の位置そのものは保存しない（Q-08）
    @Column(name = "scan_distance_m")
    private Integer scanDistanceM;

    // 更新競合の検出用（BR-078）。更新のたびに +1
    @Column(name = "version", nullable = false)
    private int version;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    /**
     * JPA が使うコンストラクタ（行の作成は H-25・H-26 を作るときに足す）。
     */
    protected Attendance() {}

    /**
     * まだ出席結果がない（未登録）かを返す。
     *
     * @return 未登録なら true
     */
    public boolean isUnregistered() {
        return attendanceStatus == AttendanceStatus.UNREGISTERED;
    }
}
