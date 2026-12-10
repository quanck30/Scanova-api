package com.quan.scanova.lesson;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.time.LocalDate;
import java.util.Collection;
import java.util.List;

/*
      ファイル名：LessonSessionRepository
      作成日：2026/12/10
      作成者：ディンビンクアン
 */
public interface LessonSessionRepository extends JpaRepository<LessonSession, Long> {

    /**
     * 学生のその日の授業回を、出席情報・科目名・担当先生の氏名と一緒に時限の順で読む（B-03）。
     * 「学生の授業回」は、その学生の出席情報の行がある授業回（api.md 13.1・db.md 6.1）。
     * 担当先生は授業（courses.teacher_id）の今の担当先生（api.md 13.3）。
     *
     * @param studentId 学生ID
     * @param date      授業日（日本時間の暦日）
     * @return その日の授業回（時限の順。なければ空）
     */
    @Query("""
            SELECT new com.quan.scanova.lesson.StudentLessonRow(ls, a, s.subjectName, t.lastName, t.firstName)
              FROM Attendance a
              JOIN LessonSession ls ON ls.lessonSessionId = a.lessonSessionId
              JOIN Course c         ON c.courseId = ls.courseId
              JOIN Subject s        ON s.subjectId = c.subjectId
              JOIN Teacher t        ON t.teacherId = c.teacherId
             WHERE a.studentId = :studentId
               AND ls.sessionDate = :date
             ORDER BY ls.periodNo
            """)
    List<StudentLessonRow> findStudentLessons(@Param("studentId") Long studentId, @Param("date") LocalDate date);

    /**
     * 学生が審査中の出席修正申請を出している授業回を返す（B-03 の requestable。BR-075）。
     * attendance_request_lessons のエンティティはまだないので、SQL で読む。
     *
     * @param studentId        学生ID
     * @param lessonSessionIds 調べる授業回ID（空でないこと）
     * @return 審査中の申請がある授業回ID
     */
    @Query(value = """
            SELECT lesson_session_id
              FROM attendance_request_lessons
             WHERE student_id = :studentId
               AND is_pending
               AND lesson_session_id IN (:lessonSessionIds)
            """, nativeQuery = true)
    List<Long> findPendingRequestLessonIds(@Param("studentId") Long studentId,
                                           @Param("lessonSessionIds") Collection<Long> lessonSessionIds);

    /**
     * 受付開始の時刻を過ぎ、まだ受付終了の時刻になっていない未実施の授業回を「受付中」にする（BR-010・BR-020）。
     *
     * @param openedBy 授業開始がこの時刻以前なら受付開始を過ぎている（今 + 20分）
     * @param closedBy 授業開始がこの時刻以前なら受付終了（今 − 21分）
     * @param now      今の時刻
     * @return 受付中にした授業回の数
     */
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query(value = """
            UPDATE lesson_sessions SET reception_status = 'OPEN', updated_at = :now
             WHERE reception_status = 'NOT_STARTED' AND start_at <= :openedBy AND start_at > :closedBy
            """, nativeQuery = true)
    int markOpen(@Param("openedBy") Instant openedBy, @Param("closedBy") Instant closedBy, @Param("now") Instant now);

    /**
     * 受付終了の時刻を過ぎたのに、まだ受付終了の処理をしていない授業回を、古い順に返す。
     *
     * @param closedBy 授業開始がこの時刻以前なら受付終了（今 − 21分）
     * @return 授業回ID
     */
    @Query(value = """
            SELECT lesson_session_id FROM lesson_sessions
             WHERE absence_processed_at IS NULL AND start_at <= :closedBy
             ORDER BY start_at
            """, nativeQuery = true)
    List<Long> findIdsToClose(@Param("closedBy") Instant closedBy);

    /**
     * 授業回を「受付終了」にし、受付終了の処理をした印（absence_processed_at）を付ける。
     * 印のない行だけを更新するので、受付終了の処理は1回だけになる（db.md 5.6）。
     *
     * @param lessonSessionId 授業回ID
     * @param now             処理した時刻
     * @return 更新した行の数（処理済みなら0）
     */
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query(value = """
            UPDATE lesson_sessions
               SET reception_status = 'CLOSED', absence_processed_at = :now, updated_at = :now
             WHERE lesson_session_id = :lessonSessionId AND absence_processed_at IS NULL
            """, nativeQuery = true)
    int markClosed(@Param("lessonSessionId") Long lessonSessionId, @Param("now") Instant now);
}
