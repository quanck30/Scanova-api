package com.quan.scanova.attendance;

import com.quan.scanova.auth.AuthContext;
import com.quan.scanova.common.error.ApiException;
import com.quan.scanova.common.error.ErrorCode;
import com.quan.scanova.common.label.CodeLabelService;
import com.quan.scanova.lesson.LessonSession;
import com.quan.scanova.lesson.ReceptionStatus;
import com.quan.scanova.lesson.ReceptionWindow;
import com.quan.scanova.lesson.StudentLessonRow;
import com.quan.scanova.student.Student;
import com.quan.scanova.student.StudentRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/*
      ファイル名：StudentAttendanceService
      作成日：2026/12/10
      作成者：ディンビンクアン
 */
// B-02 自分の出席情報（api.md 13.2）。M-005（出席状況・履歴）で使う。出席率は返さない（将来対応）
@Service
public class StudentAttendanceService {

    // 授業日は日本時間の暦日（db.md 1）
    private static final ZoneId JAPAN = ZoneId.of("Asia/Tokyo");
    // 一覧のページ分け（api.md 2.7）
    private static final int DEFAULT_SIZE = 50;
    private static final int MAX_SIZE = 200;

    private final StudentRepository studentRepository;
    private final AttendanceRepository attendanceRepository;
    private final CodeLabelService codeLabelService;
    private final ReceptionWindow receptionWindow;
    private final Clock clock;

    /**
     * サービスを作る。
     *
     * @param studentRepository    学生（アカウントから student_id を引く）
     * @param attendanceRepository 出席情報
     * @param codeLabelService     表示ラベル
     * @param receptionWindow      受付時間（受付状態を求める）
     * @param clock                今の時刻を取る時計（テストで時刻を固定できるように）
     */
    public StudentAttendanceService(StudentRepository studentRepository,
                                    AttendanceRepository attendanceRepository,
                                    CodeLabelService codeLabelService,
                                    ReceptionWindow receptionWindow,
                                    Clock clock) {
        this.studentRepository = studentRepository;
        this.attendanceRepository = attendanceRepository;
        this.codeLabelService = codeLabelService;
        this.receptionWindow = receptionWindow;
        this.clock = clock;
    }

    /**
     * B-02 ログイン中の学生の出席情報を返す。見られるのは本人の分だけ（BR-003）。
     * 期間を省略すると今月の1日〜今日（日本時間）。未来の授業回も期間に入れば返す。
     * 始めが終わりより後・ページの値が範囲外なら BAD_REQUEST、期間が1年を超えたら DATE_RANGE_TOO_LONG。
     *
     * @param auth      ログイン中の利用者（学生）
     * @param dateFrom  授業日の範囲の始め（null なら今月の1日）
     * @param dateTo    授業日の範囲の終わり（null なら今日）
     * @param subjectId 科目で絞り込む（null なら絞り込まない）
     * @param page      ページ（1から。null なら1）
     * @param size      1ページの件数（null なら50、最大200）
     * @return 1ページ分の出席情報
     */
    @Transactional(readOnly = true)
    public StudentAttendancesResponse findMine(AuthContext auth, LocalDate dateFrom, LocalDate dateTo,
                                               Long subjectId, Integer page, Integer size) {
        Instant now = Instant.now(clock);
        LocalDate today = LocalDate.ofInstant(now, JAPAN);
        LocalDate from = dateFrom != null ? dateFrom : today.withDayOfMonth(1);
        LocalDate to = dateTo != null ? dateTo : today;
        int pageNo = page != null ? page : 1;
        int pageSize = size != null ? size : DEFAULT_SIZE;
        if (from.isAfter(to) || pageNo < 1 || pageSize < 1 || pageSize > MAX_SIZE) {
            throw new ApiException(ErrorCode.BAD_REQUEST);
        }
        if (!to.isBefore(from.plusYears(1))) {
            throw new ApiException(ErrorCode.DATE_RANGE_TOO_LONG);
        }

        Student student = studentRepository.findByAccountId(auth.accountId())
                .orElseThrow(() -> new ApiException(ErrorCode.FORBIDDEN));
        Page<StudentLessonRow> rows = attendanceRepository.findStudentAttendances(
                student.getStudentId(), from, to, subjectId, PageRequest.of(pageNo - 1, pageSize));

        Map<Long, LatestRequestRow> requests = rows.isEmpty()
                ? Map.of()
                : attendanceRepository.findLatestRequests(
                                student.getStudentId(),
                                rows.stream().map(r -> r.lesson().getLessonSessionId()).toList())
                        .stream()
                        .collect(Collectors.toMap(LatestRequestRow::getLessonSessionId, Function.identity()));

        List<StudentAttendancesResponse.Item> items = rows.stream()
                .map(row -> toItem(row, requests.get(row.lesson().getLessonSessionId()), now))
                .toList();
        return new StudentAttendancesResponse(items, pageNo, pageSize, rows.getTotalElements());
    }

    /**
     * 1行を応答の形にする。
     *
     * @param row     DB から読んだ1行
     * @param request その授業回のいちばん新しい申請（なければ null）
     * @param now     受付状態を決める時刻
     * @return 応答の1行
     */
    private StudentAttendancesResponse.Item toItem(StudentLessonRow row, LatestRequestRow request, Instant now) {
        LessonSession lesson = row.lesson();
        Attendance attendance = row.attendance();
        AttendanceStatus status = attendance.getAttendanceStatus();
        ReceptionStatus reception = receptionWindow.statusAt(lesson, now);
        return new StudentAttendancesResponse.Item(
                attendance.getAttendanceId(),
                new StudentAttendancesResponse.Lesson(
                        lesson.getLessonSessionId(),
                        lesson.getSessionDate(),
                        lesson.getPeriodNo(),
                        lesson.getStartAt(),
                        row.subjectName(),
                        row.teacherLastName() + " " + row.teacherFirstName()),
                status,
                codeLabelService.label("attendance_status", status),
                reception,
                codeLabelService.label("reception_status", reception),
                attendance.getQrRegisteredAt(),
                request == null ? null : new StudentAttendancesResponse.Request(
                        request.getAttendanceRequestId(),
                        request.getRequestType(),
                        codeLabelService.label("request_type", request.getRequestType()),
                        request.getStatus(),
                        codeLabelService.label("review_status", request.getStatus())));
    }
}
