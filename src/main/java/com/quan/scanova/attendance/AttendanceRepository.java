package com.quan.scanova.attendance;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.Optional;

/*
      ファイル名：AttendanceRepository
      作成日：2026/12/10
      作成者：ディンビンクアン
 */
public interface AttendanceRepository extends JpaRepository<Attendance, Long> {

    /**
     * 学生のその授業回の出席情報を探す（UNIQUE (student_id, lesson_session_id)）。
     * 行がなければ、その授業回の対象学生ではない（BR-026。db.md 6.1）。
     *
     * @param studentId       学生ID
     * @param lessonSessionId 授業回ID
     * @return 出席情報。対象学生でなければ空
     */
    Optional<Attendance> findByStudentIdAndLessonSessionId(Long studentId, Long lessonSessionId);

    /**
     * QR 読取で出席・遅刻を登録する（B-01）。未登録で、読んだときと version が同じ行だけを更新する条件付き UPDATE。
     * 同時に先生の修正などが入っていれば0件になり、その結果を上書きしない（BR-076・BR-078。db.md 6.1）。
     * 更新後は永続性コンテキストを空にするので、続けて読むと DB の最新の値が返る。
     *
     * @param attendanceId   出席情報ID
     * @param version        読んだときの version
     * @param status         判定した出席状態（PRESENT か LATE）の名前
     * @param receivedAt     サーバーがリクエストを受信した時刻（qr_registered_at・判定に使った時刻）
     * @param accountId      読み取った学生のアカウントID（last_updated_by）
     * @param scanDistanceM  QR 発行位置からの距離（m）
     * @return 更新した行数（1 なら登録できた、0 なら既に結果があった）
     */
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query(value = """
            UPDATE attendances
               SET attendance_status = CAST(:status AS attendance_status),
                   record_source     = 'QR',
                   qr_registered_at  = :receivedAt,
                   first_recorded_at = COALESCE(first_recorded_at, :receivedAt),
                   last_updated_by   = :accountId,
                   scan_distance_m   = :scanDistanceM,
                   version           = version + 1,
                   updated_at        = :receivedAt
             WHERE attendance_id = :attendanceId
               AND attendance_status = 'UNREGISTERED'
               AND version = :version
            """, nativeQuery = true)
    int registerByQr(@Param("attendanceId") Long attendanceId,
                     @Param("version") int version,
                     @Param("status") String status,
                     @Param("receivedAt") Instant receivedAt,
                     @Param("accountId") Long accountId,
                     @Param("scanDistanceM") int scanDistanceM);
}
