package com.quan.scanova.attendance;

import com.quan.scanova.lesson.StudentLessonRow;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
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

    /**
     * 受付終了で、その授業回の未登録の行だけを欠席にし、変えた行ごとに操作履歴（SYSTEM）を書く（BR-024・BR-077。db.md 9.2）。
     * 出席・遅刻・欠席・公欠の行は変えない。QR 登録・先生の修正と同時に動いても、未登録の行だけを条件にするので上書きしない。
     *
     * @param lessonSessionId 授業回ID
     * @param now             処理した時刻
     * @return 欠席にした行の数
     */
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query(value = """
            WITH absent AS (
                UPDATE attendances
                   SET attendance_status = 'ABSENT', record_source = 'AUTO_ABSENT',
                       first_recorded_at = COALESCE(first_recorded_at, :now), last_updated_by = NULL,
                       version = version + 1, updated_at = :now
                 WHERE lesson_session_id = :lessonSessionId AND attendance_status = 'UNREGISTERED'
                RETURNING attendance_id)
            INSERT INTO audit_logs (actor_type, actor_account_id, target_type, target_id, action, occurred_at,
                                    value_before, value_after)
            SELECT 'SYSTEM', NULL, 'ATTENDANCE', attendance_id, 'AUTO_ABSENT', :now,
                   CAST('{"status":"UNREGISTERED"}' AS jsonb), CAST('{"status":"ABSENT"}' AS jsonb)
              FROM absent
            """, nativeQuery = true)
    int markAbsentIfUnregistered(@Param("lessonSessionId") Long lessonSessionId, @Param("now") Instant now);

    /**
     * 学生の出席情報を、授業回・科目名・担当先生の氏名と一緒に、授業日の新しい順 → 時限の大きい順で読む（B-02）。
     * 担当先生は授業（courses.teacher_id）の今の担当先生（api.md 13.2）。
     *
     * @param studentId 学生ID
     * @param dateFrom  授業日の範囲の始め（この日を含む）
     * @param dateTo    授業日の範囲の終わり（この日を含む）
     * @param subjectId 科目で絞り込む（null なら絞り込まない）
     * @param pageable  ページ（並び順は指定しない。クエリの順を使う）
     * @return 1ページ分の行と総件数
     */
    @Query(value = """
            SELECT new com.quan.scanova.lesson.StudentLessonRow(ls, a, s.subjectName, t.lastName, t.firstName)
              FROM Attendance a
              JOIN LessonSession ls ON ls.lessonSessionId = a.lessonSessionId
              JOIN Course c         ON c.courseId = ls.courseId
              JOIN Subject s        ON s.subjectId = c.subjectId
              JOIN Teacher t        ON t.teacherId = c.teacherId
             WHERE a.studentId = :studentId
               AND ls.sessionDate BETWEEN :dateFrom AND :dateTo
               AND (:subjectId IS NULL OR c.subjectId = :subjectId)
             ORDER BY ls.sessionDate DESC, ls.periodNo DESC
            """,
            countQuery = """
            SELECT count(a)
              FROM Attendance a
              JOIN LessonSession ls ON ls.lessonSessionId = a.lessonSessionId
              JOIN Course c         ON c.courseId = ls.courseId
             WHERE a.studentId = :studentId
               AND ls.sessionDate BETWEEN :dateFrom AND :dateTo
               AND (:subjectId IS NULL OR c.subjectId = :subjectId)
            """)
    Page<StudentLessonRow> findStudentAttendances(@Param("studentId") Long studentId,
                                                  @Param("dateFrom") LocalDate dateFrom,
                                                  @Param("dateTo") LocalDate dateTo,
                                                  @Param("subjectId") Long subjectId,
                                                  Pageable pageable);

    /**
     * 授業回ごとに、学生のいちばん新しい出席修正申請を返す（B-02 の request）。
     * attendance_requests のエンティティはまだないので、SQL で読む。
     *
     * @param studentId        学生ID
     * @param lessonSessionIds 調べる授業回ID（空でないこと）
     * @return 授業回ごとに最大1件
     */
    @Query(value = """
            SELECT DISTINCT ON (arl.lesson_session_id)
                   arl.lesson_session_id              AS lessonSessionId,
                   ar.attendance_request_id           AS attendanceRequestId,
                   CAST(ar.request_type AS text)      AS requestType,
                   CAST(ar.request_status AS text)    AS status
              FROM attendance_request_lessons arl
              JOIN attendance_requests ar ON ar.attendance_request_id = arl.attendance_request_id
             WHERE arl.student_id = :studentId
               AND arl.lesson_session_id IN (:lessonSessionIds)
             ORDER BY arl.lesson_session_id, ar.submitted_at DESC, ar.attendance_request_id DESC
            """, nativeQuery = true)
    List<LatestRequestRow> findLatestRequests(@Param("studentId") Long studentId,
                                              @Param("lessonSessionIds") Collection<Long> lessonSessionIds);
}
