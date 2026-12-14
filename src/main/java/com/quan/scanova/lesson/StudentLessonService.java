package com.quan.scanova.lesson;

import com.quan.scanova.account.AccountRole;
import com.quan.scanova.attendance.Attendance;
import com.quan.scanova.attendance.AttendanceStatus;
import com.quan.scanova.auth.AuthContext;
import com.quan.scanova.common.error.ApiException;
import com.quan.scanova.common.error.ErrorCode;
import com.quan.scanova.common.label.CodeLabelService;
import com.quan.scanova.student.Student;
import com.quan.scanova.student.StudentRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Set;

/*
      ファイル名：StudentLessonService
      作成日：2026/12/10
      作成者：ディンビンクアン
 */
// B-03 指定日の自分の授業回（api.md 13.3）。M-002 ホームの「本日の授業」と M-007 の対象授業の選択で使う
@Service
public class StudentLessonService {

    private final StudentRepository studentRepository;
    private final LessonSessionRepository lessonSessionRepository;
    private final CodeLabelService codeLabelService;
    private final ReceptionWindow receptionWindow;
    private final Clock clock;

    /**
     * サービスを作る。
     *
     * @param studentRepository       学生（アカウントから student_id を引く）
     * @param lessonSessionRepository 授業回
     * @param codeLabelService        表示ラベル
     * @param receptionWindow         受付時間（受付状態と受付開始・終了の時刻を求める）
     * @param clock                   今の時刻を取る時計（テストで時刻を固定できるように）
     */
    public StudentLessonService(StudentRepository studentRepository,
                                LessonSessionRepository lessonSessionRepository,
                                CodeLabelService codeLabelService,
                                ReceptionWindow receptionWindow,
                                Clock clock) {
        this.studentRepository = studentRepository;
        this.lessonSessionRepository = lessonSessionRepository;
        this.codeLabelService = codeLabelService;
        this.receptionWindow = receptionWindow;
        this.clock = clock;
    }

    /**
     * B-03 ログイン中の学生の、指定日の授業回を返す。過去・未来のどちらの日も指定できる（BR-033）。
     * 見られるのは本人の授業回だけ（BR-003）。学生以外は FORBIDDEN。
     *
     * @param auth ログイン中の利用者
     * @param date 授業日
     * @return その日の授業回（時限の順）
     */
    @Transactional(readOnly = true)
    public StudentLessonsResponse findByDate(AuthContext auth, LocalDate date) {
        auth.requireRole(AccountRole.STUDENT);
        Student student = studentRepository.findByAccountId(auth.accountId())
                .orElseThrow(() -> new ApiException(ErrorCode.FORBIDDEN));
        Instant now = Instant.now(clock);

        List<StudentLessonRow> rows = lessonSessionRepository.findStudentLessons(student.getStudentId(), date);
        Set<Long> pending = rows.isEmpty()
                ? Set.of()
                : Set.copyOf(lessonSessionRepository.findPendingRequestLessonIds(
                        student.getStudentId(),
                        rows.stream().map(r -> r.lesson().getLessonSessionId()).toList()));

        List<StudentLessonsResponse.Item> items = rows.stream()
                .map(row -> toItem(row, pending, now))
                .toList();
        return new StudentLessonsResponse(date, items);
    }

    /**
     * 1行を応答の形にする。
     *
     * @param row     DB から読んだ1行
     * @param pending 審査中の申請がある授業回ID
     * @param now     受付状態を決める時刻
     * @return 応答の1行
     */
    private StudentLessonsResponse.Item toItem(StudentLessonRow row, Set<Long> pending, Instant now) {
        LessonSession lesson = row.lesson();
        Attendance attendance = row.attendance();
        AttendanceStatus status = attendance.getAttendanceStatus();
        ReceptionStatus reception = receptionWindow.statusAt(lesson, now);
        String reason = notRequestableReason(status, pending.contains(lesson.getLessonSessionId()));
        return new StudentLessonsResponse.Item(
                lesson.getLessonSessionId(),
                lesson.getPeriodNo(),
                lesson.getStartAt(),
                lesson.getEndAt(),
                row.subjectName(),
                row.teacherLastName() + " " + row.teacherFirstName(),
                attendance.getAttendanceId(),
                status,
                codeLabelService.label("attendance_status", status),
                reception,
                codeLabelService.label("reception_status", reception),
                receptionWindow.opensAt(lesson),
                receptionWindow.closesAt(lesson),
                reason == null,
                reason);
    }

    /**
     * 出席修正申請の対象にできない理由を返す。B-04 の検証順序（公欠 → 審査中の申請）に合わせる。
     *
     * @param status         今の出席状態
     * @param hasPendingRequest 審査中の申請があるか
     * @return ALREADY_EXCUSED／PENDING_REQUEST。申請できるときは null
     */
    private String notRequestableReason(AttendanceStatus status, boolean hasPendingRequest) {
        if (status == AttendanceStatus.EXCUSED) {
            return "ALREADY_EXCUSED";
        }
        if (hasPendingRequest) {
            return "PENDING_REQUEST";
        }
        return null;
    }
}
