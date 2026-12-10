package com.quan.scanova.attendance;

import com.quan.scanova.account.AccountRole;
import com.quan.scanova.auth.AuthContext;
import com.quan.scanova.common.error.ApiException;
import com.quan.scanova.common.error.ErrorCode;
import com.quan.scanova.common.geo.GeoDistance;
import com.quan.scanova.common.idempotency.OperationResult;
import com.quan.scanova.common.idempotency.OperationResultRepository;
import com.quan.scanova.common.label.CodeLabelService;
import com.quan.scanova.course.Course;
import com.quan.scanova.course.CourseRepository;
import com.quan.scanova.device.DeviceUsageStatus;
import com.quan.scanova.device.RegisteredDevice;
import com.quan.scanova.device.RegisteredDeviceRepository;
import com.quan.scanova.lesson.LessonSession;
import com.quan.scanova.lesson.LessonSessionRepository;
import com.quan.scanova.qr.QrSession;
import com.quan.scanova.qr.QrSessionRepository;
import com.quan.scanova.qr.QrSessionStatus;
import com.quan.scanova.student.Student;
import com.quan.scanova.student.StudentRepository;
import com.quan.scanova.subject.Subject;
import com.quan.scanova.subject.SubjectRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.ObjectMapper;

import java.time.Clock;
import java.time.Instant;
import java.util.Map;
import java.util.Optional;

/*
      ファイル名：ScanService
      作成日：2026/12/10
      作成者：ディンビンクアン
 */
// B-01 QR読取・出席登録（api.md 4）。学生はQRの内容と位置だけを送り、本人・端末・時刻はサーバーが決める
// 未対応：同じ Idempotency-Key の同時送信（OPERATION_IN_PROGRESS）と RATE_LIMITED（api.md 2.5・4.4.1）
@Service
public class ScanService {

    // QR 発行位置から 100m 以内なら登録できる（BR-028）
    private static final double MAX_DISTANCE_M = 100;
    // operation_results.operation_type・target_type
    private static final String OPERATION_TYPE = "QR_REGISTER";
    private static final String TARGET_TYPE = "ATTENDANCE";

    private final StudentRepository studentRepository;
    private final RegisteredDeviceRepository registeredDeviceRepository;
    private final QrSessionRepository qrSessionRepository;
    private final LessonSessionRepository lessonSessionRepository;
    private final CourseRepository courseRepository;
    private final SubjectRepository subjectRepository;
    private final AttendanceRepository attendanceRepository;
    private final OperationResultRepository operationResultRepository;
    private final CodeLabelService codeLabelService;
    private final ObjectMapper objectMapper;
    private final Clock clock;

    /**
     * サービスを作る。
     *
     * @param studentRepository          学生（アカウントから student_id を引く）
     * @param registeredDeviceRepository 登録端末
     * @param qrSessionRepository        QR 発行セッション
     * @param lessonSessionRepository    授業回
     * @param courseRepository           授業（科目を引く）
     * @param subjectRepository          科目（応答の科目名）
     * @param attendanceRepository       出席情報
     * @param operationResultRepository  処理結果（Idempotency-Key）
     * @param codeLabelService           表示ラベル
     * @param objectMapper               応答を operation_results に保存する形（Map）に変える
     * @param clock                      今の時刻を取る時計（テストで時刻を固定できるように）
     */
    public ScanService(StudentRepository studentRepository,
                       RegisteredDeviceRepository registeredDeviceRepository,
                       QrSessionRepository qrSessionRepository,
                       LessonSessionRepository lessonSessionRepository,
                       CourseRepository courseRepository,
                       SubjectRepository subjectRepository,
                       AttendanceRepository attendanceRepository,
                       OperationResultRepository operationResultRepository,
                       CodeLabelService codeLabelService,
                       ObjectMapper objectMapper,
                       Clock clock) {
        this.studentRepository = studentRepository;
        this.registeredDeviceRepository = registeredDeviceRepository;
        this.qrSessionRepository = qrSessionRepository;
        this.lessonSessionRepository = lessonSessionRepository;
        this.courseRepository = courseRepository;
        this.subjectRepository = subjectRepository;
        this.attendanceRepository = attendanceRepository;
        this.operationResultRepository = operationResultRepository;
        this.codeLabelService = codeLabelService;
        this.objectMapper = objectMapper;
        this.clock = clock;
    }

    /**
     * B-01 QR を読み取って出席を登録する（検証順序は api.md 4.5）。
     * 処理済みの Idempotency-Key なら、保存した応答をそのまま返す。
     * 成功（RECORDED・ALREADY_RECORDED）の応答は operation_results に保存する。エラーは保存しない（同じキーで改めて検証するため）。
     *
     * @param auth           ログイン中の利用者
     * @param idempotencyKey Idempotency-Key（Controller で UUID の形を確かめたもの）
     * @param request        リクエストボディ
     * @return 応答（新しく処理したときは ScanResponse、処理済みのキーなら保存した Map）
     */
    @Transactional
    public Object scan(AuthContext auth, String idempotencyKey, ScanRequest request) {
        // 受信時刻。受付時間・出席と遅刻の判定にこの時刻を使う（BR-021）
        Instant now = Instant.now(clock);

        // 1 の続き：学生だけ（学生アプリの API）
        auth.requireRole(AccountRole.STUDENT);

        // 2 Idempotency-Key が処理済みか
        Optional<OperationResult> done = operationResultRepository
                .findByOperationKeyAndAccountIdAndExpiresAtAfter(idempotencyKey, auth.accountId(), now);
        if (done.isPresent()) {
            return done.get().getResultPayload();
        }

        // 3 登録端末（BR-044・BR-052）
        requireUsableDevice(auth);

        // 4 QR の有効性。今表示している QR で、期限が切れていないこと（期限切れと不正は区別しない）
        QrSession qr = qrSessionRepository.findByCurrentTokenAndStatus(request.qrCode(), QrSessionStatus.ACTIVE)
                .filter(s -> s.getCurrentExpiresAt() != null && s.getCurrentExpiresAt().isAfter(now))
                .orElseThrow(() -> new ApiException(ErrorCode.QR_INVALID));

        // 5 対象学生か（その授業回に出席情報の行があるか。BR-026）
        Student student = studentRepository.findByAccountId(auth.accountId())
                .orElseThrow(() -> new ApiException(ErrorCode.FORBIDDEN));
        Attendance attendance = attendanceRepository
                .findByStudentIdAndLessonSessionId(student.getStudentId(), qr.getLessonSessionId())
                .orElseThrow(() -> new ApiException(ErrorCode.NOT_IN_CLASS));
        LessonSession lesson = lessonSessionRepository.findById(qr.getLessonSessionId()).orElseThrow();

        // 6 既に結果があれば上書きせず、今の結果を返す（BR-076）
        if (!attendance.isUnregistered()) {
            return save(idempotencyKey, auth, attendance, alreadyRecorded(attendance, lesson));
        }

        // 7 受付時間（授業開始20分前〜21分後の直前。BR-020）
        if (lesson.isBeforeReception(now)) {
            throw new ApiException(ErrorCode.NOT_OPEN_YET);
        }
        if (lesson.isReceptionClosedAt(now)) {
            throw new ApiException(ErrorCode.RECEPTION_CLOSED);
        }

        // 8 位置（BR-028）
        int distance = checkLocation(request.location(), qr);

        // 9 新規登録。授業開始と同じ分までは出席、それより後は遅刻（BR-022・BR-023）
        AttendanceStatus status = lesson.isPresentAt(now) ? AttendanceStatus.PRESENT : AttendanceStatus.LATE;
        int updated = attendanceRepository.registerByQr(
                attendance.getAttendanceId(), attendance.getVersion(), status.name(),
                now, auth.accountId(), distance);
        if (updated == 0) {
            // 読んだ後に先生の登録などが入った。その結果を上書きせずに返す（BR-076・BR-078）
            Attendance latest = attendanceRepository.findById(attendance.getAttendanceId()).orElseThrow();
            return save(idempotencyKey, auth, latest, alreadyRecorded(latest, lesson));
        }
        ScanResponse response = new ScanResponse(
                "RECORDED",
                new ScanResponse.Scan(status, label(status), now),
                new ScanResponse.Current(status, label(status)),
                lessonOf(lesson));
        return save(idempotencyKey, auth, attendance, response);
    }

    /**
     * セッションに紐づく登録端末で QR 登録できるかを確かめる。
     * 端末がない・論理削除済み・ログイン停止中なら DEVICE_MISMATCH、利用不可なら DEVICE_UNAVAILABLE。
     *
     * @param auth ログイン中の利用者
     */
    private void requireUsableDevice(AuthContext auth) {
        RegisteredDevice device = Optional.ofNullable(auth.registeredDeviceId())
                .flatMap(registeredDeviceRepository::findById)
                .filter(d -> d.getDeletedAt() == null && !d.isLoginBlocked())
                .orElseThrow(() -> new ApiException(ErrorCode.DEVICE_MISMATCH));
        if (device.getUsageStatus() == DeviceUsageStatus.UNAVAILABLE) {
            throw new ApiException(ErrorCode.DEVICE_UNAVAILABLE);
        }
    }

    /**
     * 位置を確かめ、QR 発行位置からの距離を返す。
     * 不足・範囲外なら LOCATION_UNAVAILABLE、模擬位置なら LOCATION_MOCKED、100m を超えたら OUT_OF_RANGE。
     *
     * @param location 学生の位置（null のこともある）
     * @param qr       QR 発行セッション（基準位置）
     * @return 距離（m。四捨五入）
     */
    private int checkLocation(ScanRequest.Location location, QrSession qr) {
        if (location == null || location.latitude() == null || location.longitude() == null
                || location.isMock() == null
                || !Double.isFinite(location.latitude()) || !Double.isFinite(location.longitude())
                || Math.abs(location.latitude()) > 90 || Math.abs(location.longitude()) > 180) {
            throw new ApiException(ErrorCode.LOCATION_UNAVAILABLE);
        }
        if (location.isMock()) {
            throw new ApiException(ErrorCode.LOCATION_MOCKED);
        }
        double meters = GeoDistance.meters(
                qr.getBaseLatitude().doubleValue(), qr.getBaseLongitude().doubleValue(),
                location.latitude(), location.longitude());
        if (meters > MAX_DISTANCE_M) {
            throw new ApiException(ErrorCode.OUT_OF_RANGE);
        }
        return (int) Math.round(meters);
    }

    /**
     * 既に結果がある場合の応答を作る。QR 登録がある（qr_registered_at がある）ときだけ scan を入れる。
     * スキャン時の状態は、qr_registered_at を授業開始時刻と比べて求め直す（後で先生が直しても変わらない）。
     *
     * @param attendance 出席情報
     * @param lesson     授業回
     * @return ALREADY_RECORDED の応答
     */
    private ScanResponse alreadyRecorded(Attendance attendance, LessonSession lesson) {
        ScanResponse.Scan scan = null;
        if (attendance.getQrRegisteredAt() != null) {
            AttendanceStatus scanned = lesson.isPresentAt(attendance.getQrRegisteredAt())
                    ? AttendanceStatus.PRESENT : AttendanceStatus.LATE;
            scan = new ScanResponse.Scan(scanned, label(scanned), attendance.getQrRegisteredAt());
        }
        AttendanceStatus current = attendance.getAttendanceStatus();
        return new ScanResponse(
                "ALREADY_RECORDED",
                scan,
                new ScanResponse.Current(current, label(current)),
                lessonOf(lesson));
    }

    /**
     * 応答の lesson を作る。
     *
     * @param lesson 授業回
     * @return 授業回ID・科目名・時限・開始日時
     */
    private ScanResponse.Lesson lessonOf(LessonSession lesson) {
        String courseName = courseRepository.findById(lesson.getCourseId())
                .map(Course::getSubjectId)
                .flatMap(subjectRepository::findById)
                .map(Subject::getSubjectName)
                .orElseThrow();
        return new ScanResponse.Lesson(
                lesson.getLessonSessionId(), courseName, lesson.getPeriodNo(), lesson.getStartAt());
    }

    /**
     * 成功の応答を operation_results に保存して、そのまま返す。
     *
     * @param idempotencyKey Idempotency-Key
     * @param auth           ログイン中の利用者
     * @param attendance     対象の出席情報
     * @param response       返す応答
     * @return response
     */
    private ScanResponse save(String idempotencyKey, AuthContext auth, Attendance attendance, ScanResponse response) {
        Map<String, Object> payload = objectMapper.convertValue(response, new TypeReference<>() {});
        operationResultRepository.save(OperationResult.succeeded(
                idempotencyKey, auth.accountId(), OPERATION_TYPE, TARGET_TYPE,
                attendance.getAttendanceId(), payload, Instant.now(clock)));
        return response;
    }

    /**
     * 出席状態の日本語ラベルを返す。
     *
     * @param status 出席状態
     * @return ラベル（例：出席）
     */
    private String label(AttendanceStatus status) {
        return codeLabelService.label("attendance_status", status);
    }
}
