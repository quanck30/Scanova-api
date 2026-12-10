package com.quan.scanova.qr;

import com.quan.scanova.account.AccountRole;
import com.quan.scanova.auth.AuthContext;
import com.quan.scanova.common.error.ApiException;
import com.quan.scanova.common.error.ErrorCode;
import com.quan.scanova.common.label.CodeLabelService;
import com.quan.scanova.course.Course;
import com.quan.scanova.course.CourseRepository;
import com.quan.scanova.lesson.LessonSession;
import com.quan.scanova.lesson.LessonSessionRepository;
import com.quan.scanova.lesson.ReceptionStatus;
import com.quan.scanova.lesson.ReceptionWindow;
import com.quan.scanova.schoolclass.SchoolClass;
import com.quan.scanova.schoolclass.SchoolClassRepository;
import com.quan.scanova.subject.Subject;
import com.quan.scanova.subject.SubjectRepository;
import com.quan.scanova.teacher.Teacher;
import com.quan.scanova.teacher.TeacherRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;

/*
      ファイル名：QrSessionService
      作成日：2026/12/10
      作成者：ディンビンクアン
 */

// C QR発行（api.md 5）。C-01 発行開始・C-02 現在のQRの取得
// 180秒ごとの自動更新と授業開始21分後の受付終了は、サーバーの時刻処理（ReceptionJob）が行う（api.md 5.1）
@Service
public class QrSessionService {

    // QR は発行・更新から180秒で作り直す（BR-012）
    private static final Duration QR_LIFETIME = Duration.ofSeconds(180);
    // 手動再発行は直前の発行から30秒後から（BR-015）
    private static final Duration REISSUE_INTERVAL = Duration.ofSeconds(30);
    // qr_sessions.base_latitude・base_longitude は NUMERIC(9, 6)
    private static final int COORDINATE_SCALE = 6;

    private final LessonSessionRepository lessonSessionRepository;
    private final CourseRepository courseRepository;
    private final SubjectRepository subjectRepository;
    private final SchoolClassRepository schoolClassRepository;
    private final TeacherRepository teacherRepository;
    private final QrSessionRepository qrSessionRepository;
    private final CodeLabelService codeLabelService;
    private final ReceptionWindow receptionWindow;
    private final Clock clock;

    /**
     * サービスを作る。
     *
     * @param lessonSessionRepository 授業回
     * @param courseRepository        授業（担当先生の確認と科目・クラスを引くため）
     * @param subjectRepository       科目（応答の科目名）
     * @param schoolClassRepository   クラス（応答のクラス名）
     * @param teacherRepository       先生（ログイン中の先生の teacher_id を引くため）
     * @param qrSessionRepository     QR 発行セッション
     * @param codeLabelService        表示ラベル
     * @param receptionWindow         受付時間（発行できる時間・受付状態を求める）
     * @param clock                   今の時刻を取る時計（テストで時刻を固定できるように）
     */
    public QrSessionService(LessonSessionRepository lessonSessionRepository,
                            CourseRepository courseRepository,
                            SubjectRepository subjectRepository,
                            SchoolClassRepository schoolClassRepository,
                            TeacherRepository teacherRepository,
                            QrSessionRepository qrSessionRepository,
                            CodeLabelService codeLabelService,
                            ReceptionWindow receptionWindow,
                            Clock clock) {
        this.lessonSessionRepository = lessonSessionRepository;
        this.courseRepository = courseRepository;
        this.subjectRepository = subjectRepository;
        this.schoolClassRepository = schoolClassRepository;
        this.teacherRepository = teacherRepository;
        this.qrSessionRepository = qrSessionRepository;
        this.codeLabelService = codeLabelService;
        this.receptionWindow = receptionWindow;
        this.clock = clock;
    }

    /**
     * C-01 発行開始（api.md 5.3・5.7）。その授業回に発行中のセッションがあれば、新しく作らずそれを返す。
     * 2つの画面が同時に開始すると、部分UNIQUE（授業回ごとに ACTIVE は1件）で片方の保存が失敗する。
     * そのときは呼び出し側（QrSessionController）がもう一度呼び、発行中のセッションとして 200 で返す。
     *
     * @param auth            ログイン中の利用者
     * @param lessonSessionId 授業回ID
     * @param request         リクエストボディ（ないときは null）
     * @return 応答と、新しく作ったか（201）・既にあったか（200）
     */
    @Transactional
    public IssueResult issue(AuthContext auth, Long lessonSessionId, IssueQrRequest request) {
        Instant now = Instant.now(clock);

        // 2 授業回があるか・3 ロールと担当
        LessonSession lesson = findLesson(lessonSessionId);
        Course course = courseRepository.findById(lesson.getCourseId()).orElseThrow();
        requireIssuer(auth, course);

        // 4 発行できる時間か（授業開始20分前〜21分後の直前。BR-011・BR-019）
        if (receptionWindow.isBeforeOpen(lesson, now)) {
            throw new ApiException(ErrorCode.NOT_OPEN_YET);
        }
        if (receptionWindow.isClosed(lesson, now)) {
            throw new ApiException(ErrorCode.RECEPTION_CLOSED);
        }

        // 5 発行中のセッションがあれば、それを返す（送られた位置は使わない。BR-018）
        var active = qrSessionRepository.findByLessonSessionIdAndStatus(lessonSessionId, QrSessionStatus.ACTIVE);
        if (active.isPresent()) {
            return new IssueResult(toResponse(active.get(), lesson, course, now), false);
        }

        // 6 位置情報
        IssueQrRequest.Location location = request == null ? null : request.location();
        if (!isValidLocation(location)) {
            throw new ApiException(ErrorCode.LOCATION_UNAVAILABLE);
        }

        // 7 新しく作る。最初の QR の期限は180秒後か受付終了の早い方
        QrSession session = QrSession.start(
                lessonSessionId,
                auth.accountId(),
                toCoordinate(location.latitude()),
                toCoordinate(location.longitude()),
                QrTokens.newQrCode(),
                now,
                expiresAt(now, lesson));
        qrSessionRepository.saveAndFlush(session);
        return new IssueResult(toResponse(session, lesson, course, now), true);
    }

    /**
     * C-02 現在の QR を返す（api.md 5.4）。受付終了後は ENDED のセッション（qrCode は null）を返す。
     * 検証の順は C-01 と同じく、授業回の有無 → ロールと担当。
     *
     * @param auth            ログイン中の利用者
     * @param lessonSessionId 授業回ID
     * @return 今の発行セッション
     */
    @Transactional(readOnly = true)
    public QrSessionResponse current(AuthContext auth, Long lessonSessionId) {
        Instant now = Instant.now(clock);

        LessonSession lesson = findLesson(lessonSessionId);
        Course course = courseRepository.findById(lesson.getCourseId()).orElseThrow();
        requireIssuer(auth, course);

        QrSession session = qrSessionRepository
                .findFirstByLessonSessionIdOrderByStartedAtDesc(lessonSessionId)
                .orElseThrow(() -> new ApiException(ErrorCode.QR_SESSION_NOT_STARTED));
        return toResponse(session, lesson, course, now);
    }

    /**
     * 授業回を探す。なければ NOT_FOUND。
     *
     * @param lessonSessionId 授業回ID
     * @return 授業回
     */
    private LessonSession findLesson(Long lessonSessionId) {
        return lessonSessionRepository.findById(lessonSessionId)
                .orElseThrow(() -> new ApiException(ErrorCode.NOT_FOUND));
    }

    /**
     * QR を発行・表示できる人かを確かめる（api.md 5.1）。先生は担当授業回だけ、管理者はすべての授業回。
     * それ以外（学生・システム管理者・担当外の先生）は FORBIDDEN。
     *
     * @param auth   ログイン中の利用者
     * @param course 授業回の授業
     */
    private void requireIssuer(AuthContext auth, Course course) {
        auth.requireRole(AccountRole.TEACHER, AccountRole.ADMIN);
        if (auth.role() == AccountRole.TEACHER) {
            Long teacherId = teacherRepository.findByAccountId(auth.accountId())
                    .map(Teacher::getTeacherId)
                    .orElse(null);
            if (!course.getTeacherId().equals(teacherId)) {
                throw new ApiException(ErrorCode.FORBIDDEN);
            }
        }
    }

    /**
     * QR の有効期限を求める。作ってから180秒後。ただし受付終了の時刻を超えない（BR-012・BR-019）。
     *
     * @param issuedAt QR を作った時刻
     * @param lesson   授業回
     * @return 有効期限
     */
    private Instant expiresAt(Instant issuedAt, LessonSession lesson) {
        Instant byLifetime = issuedAt.plus(QR_LIFETIME);
        Instant closesAt = receptionWindow.closesAt(lesson);
        return byLifetime.isBefore(closesAt) ? byLifetime : closesAt;
    }

    /**
     * 位置が揃っていて、範囲内（緯度 −90〜90、経度 −180〜180）かを返す。
     *
     * @param location 送られた位置（null のこともある）
     * @return 使える位置なら true
     */
    private boolean isValidLocation(IssueQrRequest.Location location) {
        if (location == null || location.latitude() == null || location.longitude() == null) {
            return false;
        }
        double lat = location.latitude();
        double lon = location.longitude();
        return Double.isFinite(lat) && Double.isFinite(lon)
                && lat >= -90 && lat <= 90
                && lon >= -180 && lon <= 180;
    }

    /**
     * 緯度・経度を DB の列（NUMERIC(9, 6)）に合わせて小数6桁にする。
     *
     * @param value 緯度か経度
     * @return 小数6桁に丸めた値
     */
    private BigDecimal toCoordinate(double value) {
        return BigDecimal.valueOf(value).setScale(COORDINATE_SCALE, RoundingMode.HALF_UP);
    }

    /**
     * 発行セッションを api.md 5.2 の形にする。
     *
     * @param session 発行セッション
     * @param lesson  授業回
     * @param course  授業回の授業
     * @param now     応答を作る時刻（serverTime）
     * @return 応答
     */
    private QrSessionResponse toResponse(QrSession session, LessonSession lesson, Course course, Instant now) {
        String courseName = subjectRepository.findById(course.getSubjectId())
                .map(Subject::getSubjectName).orElseThrow();
        String className = schoolClassRepository.findById(course.getClassId())
                .map(SchoolClass::getClassName).orElseThrow();
        boolean active = session.isActive();
        ReceptionStatus reception = receptionWindow.statusAt(lesson, now);
        return new QrSessionResponse(
                session.getQrSessionId(),
                session.getStatus(),
                reception.name(),
                codeLabelService.label("reception_status", reception),
                session.getCurrentToken(),
                session.getCurrentIssuedAt(),
                session.getCurrentExpiresAt(),
                active ? session.getCurrentIssuedAt().plus(REISSUE_INTERVAL) : null,
                receptionWindow.opensAt(lesson),
                receptionWindow.closesAt(lesson),
                now,
                new QrSessionResponse.Lesson(
                        lesson.getLessonSessionId(),
                        courseName,
                        className,
                        lesson.getSessionDate(),
                        lesson.getPeriodNo(),
                        lesson.getStartAt()));
    }

    // C-01 の結果。created が true なら 201、false（発行中のセッションを返した）なら 200
    public record IssueResult(QrSessionResponse body, boolean created) {
    }
}
