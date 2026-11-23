-- Scanova 初期スキーマ（DB設計 docs/design/db.md の 22 テーブル・17 ENUM）
-- TIMESTAMP は timestamptz（UTC で保存）。初期データ（periods・code_labels・SA001）は別のマイグレーションで入れる。

-- =========================================================
-- ENUM 型（db.md 9.5）
-- =========================================================
CREATE TYPE account_role AS ENUM ('STUDENT', 'TEACHER', 'ADMIN', 'SYSTEM_ADMIN');
CREATE TYPE account_status AS ENUM ('ACTIVE', 'DISABLED');
CREATE TYPE active_status AS ENUM ('ACTIVE', 'INACTIVE');
CREATE TYPE enrollment_status AS ENUM ('ENROLLED', 'WITHDRAWN', 'GRADUATED');
CREATE TYPE session_revoked_reason AS ENUM ('LOGOUT', 'PASSWORD_CHANGED', 'DEVICE_CHANGE', 'LOGIN_ELSEWHERE', 'PASSWORD_REISSUED', 'ACCOUNT_DISABLED');
CREATE TYPE session_client AS ENUM ('APP', 'WEB');
CREATE TYPE holiday_kind AS ENUM ('NATIONAL_HOLIDAY', 'SCHOOL_HOLIDAY', 'OTHER');
CREATE TYPE reception_status AS ENUM ('NOT_STARTED', 'OPEN', 'CLOSED');
CREATE TYPE attendance_status AS ENUM ('UNREGISTERED', 'PRESENT', 'LATE', 'ABSENT', 'EXCUSED');
CREATE TYPE record_source AS ENUM ('NONE', 'QR', 'TEACHER', 'REQUEST_APPROVAL', 'ADMIN_DIRECT', 'ADMIN_CANCEL', 'AUTO_ABSENT');
CREATE TYPE qr_session_status AS ENUM ('ACTIVE', 'ENDED');
CREATE TYPE device_usage_status AS ENUM ('AVAILABLE', 'UNAVAILABLE');
CREATE TYPE device_loss_type AS ENUM ('LOST', 'BROKEN', 'OTHER');
CREATE TYPE review_status AS ENUM ('PENDING', 'APPROVED', 'REJECTED');
CREATE TYPE request_type AS ENUM ('EXCUSED_ABSENCE', 'TRANSPORT_DELAY');
CREATE TYPE actor_type AS ENUM ('USER', 'SYSTEM');
CREATE TYPE operation_result_status AS ENUM ('PROCESSING', 'SUCCEEDED', 'FAILED');

-- =========================================================
-- 5.3 periods（時限マスタ）
-- =========================================================
CREATE TABLE periods (
    period_no  SMALLINT PRIMARY KEY,
    start_time TIME     NOT NULL,
    end_time   TIME     NOT NULL
);

-- =========================================================
-- 4.1 accounts（アカウント）
-- =========================================================
CREATE TABLE accounts (
    account_id           BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    login_id             VARCHAR(50)    NOT NULL,
    password_hash        VARCHAR(255)   NOT NULL,
    role                 account_role   NOT NULL,
    school_email         VARCHAR(255),
    status               account_status NOT NULL DEFAULT 'ACTIVE',
    must_change_password BOOLEAN        NOT NULL DEFAULT TRUE,
    failed_login_count   SMALLINT       NOT NULL DEFAULT 0,
    locked_until         TIMESTAMPTZ,
    created_at           TIMESTAMPTZ    NOT NULL DEFAULT now(),
    updated_at           TIMESTAMPTZ    NOT NULL DEFAULT now(),
    CONSTRAINT uq_accounts_login_id UNIQUE (login_id)
);
-- 学校メールは入力されたときだけ重複不可（BR-059）
CREATE UNIQUE INDEX uq_accounts_school_email ON accounts (school_email) WHERE school_email IS NOT NULL;

-- =========================================================
-- 4.5 classes（クラス）
-- =========================================================
CREATE TABLE classes (
    class_id      BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    class_code    VARCHAR(20)   NOT NULL,
    academic_year SMALLINT      NOT NULL,
    class_name    VARCHAR(50)   NOT NULL,
    status        active_status NOT NULL DEFAULT 'ACTIVE',
    created_at    TIMESTAMPTZ   NOT NULL DEFAULT now(),
    updated_at    TIMESTAMPTZ   NOT NULL DEFAULT now(),
    CONSTRAINT uq_classes_year_code UNIQUE (academic_year, class_code)
);

-- =========================================================
-- 4.3 students（学生情報）
-- =========================================================
CREATE TABLE students (
    student_id        BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    account_id        BIGINT            NOT NULL,
    class_id          BIGINT            NOT NULL,
    last_name         VARCHAR(50)       NOT NULL,
    first_name        VARCHAR(50)       NOT NULL,
    last_name_kana    VARCHAR(50)       NOT NULL,
    first_name_kana   VARCHAR(50)       NOT NULL,
    birth_date        DATE,
    postal_code       VARCHAR(8),
    address           VARCHAR(255),
    enrollment_status enrollment_status NOT NULL DEFAULT 'ENROLLED',
    left_at           DATE,
    created_at        TIMESTAMPTZ       NOT NULL DEFAULT now(),
    updated_at        TIMESTAMPTZ       NOT NULL DEFAULT now(),
    CONSTRAINT uq_students_account UNIQUE (account_id),
    CONSTRAINT fk_students_account FOREIGN KEY (account_id) REFERENCES accounts (account_id) ON DELETE RESTRICT,
    CONSTRAINT fk_students_class   FOREIGN KEY (class_id)   REFERENCES classes (class_id)   ON DELETE RESTRICT
);
CREATE INDEX ix_students_class ON students (class_id);

-- =========================================================
-- 4.4 teachers（先生情報）
-- =========================================================
CREATE TABLE teachers (
    teacher_id        BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    account_id        BIGINT        NOT NULL,
    last_name         VARCHAR(50)   NOT NULL,
    first_name        VARCHAR(50)   NOT NULL,
    last_name_kana    VARCHAR(50)   NOT NULL,
    first_name_kana   VARCHAR(50)   NOT NULL,
    birth_date        DATE,
    postal_code       VARCHAR(8),
    address           VARCHAR(255),
    employment_status active_status NOT NULL DEFAULT 'ACTIVE',
    created_at        TIMESTAMPTZ   NOT NULL DEFAULT now(),
    updated_at        TIMESTAMPTZ   NOT NULL DEFAULT now(),
    CONSTRAINT uq_teachers_account UNIQUE (account_id),
    CONSTRAINT fk_teachers_account FOREIGN KEY (account_id) REFERENCES accounts (account_id) ON DELETE RESTRICT
);

-- =========================================================
-- 4.6 admins（管理者情報）。role = ADMIN の検証はアプリ側
-- =========================================================
CREATE TABLE admins (
    admin_id        BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    account_id      BIGINT      NOT NULL,
    last_name       VARCHAR(50) NOT NULL,
    first_name      VARCHAR(50) NOT NULL,
    last_name_kana  VARCHAR(50) NOT NULL,
    first_name_kana VARCHAR(50) NOT NULL,
    created_at      TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at      TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT uq_admins_account UNIQUE (account_id),
    CONSTRAINT fk_admins_account FOREIGN KEY (account_id) REFERENCES accounts (account_id) ON DELETE RESTRICT
);

-- =========================================================
-- 5.1 subjects（科目）
-- =========================================================
CREATE TABLE subjects (
    subject_id   BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    subject_name VARCHAR(100)  NOT NULL,
    status       active_status NOT NULL DEFAULT 'ACTIVE',
    created_at   TIMESTAMPTZ   NOT NULL DEFAULT now(),
    updated_at   TIMESTAMPTZ   NOT NULL DEFAULT now(),
    CONSTRAINT uq_subjects_name UNIQUE (subject_name)
);

-- =========================================================
-- 5.2 courses（授業）
-- =========================================================
CREATE TABLE courses (
    course_id  BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    subject_id BIGINT        NOT NULL,
    class_id   BIGINT        NOT NULL,
    teacher_id BIGINT        NOT NULL,
    term_no    SMALLINT      NOT NULL,
    status     active_status NOT NULL DEFAULT 'ACTIVE',
    created_at TIMESTAMPTZ   NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ   NOT NULL DEFAULT now(),
    CONSTRAINT uq_courses UNIQUE (subject_id, class_id, teacher_id, term_no),
    CONSTRAINT fk_courses_subject FOREIGN KEY (subject_id) REFERENCES subjects (subject_id) ON DELETE RESTRICT,
    CONSTRAINT fk_courses_class   FOREIGN KEY (class_id)   REFERENCES classes (class_id)    ON DELETE RESTRICT,
    CONSTRAINT fk_courses_teacher FOREIGN KEY (teacher_id) REFERENCES teachers (teacher_id) ON DELETE RESTRICT
);
CREATE INDEX ix_courses_class ON courses (class_id);
CREATE INDEX ix_courses_teacher ON courses (teacher_id);

-- =========================================================
-- 5.4 course_schedules（授業スケジュール）
-- 期間の重なり（BR-008・009）はアプリ側で検証する
-- =========================================================
CREATE TABLE course_schedules (
    schedule_id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    course_id   BIGINT      NOT NULL,
    weekday     SMALLINT    NOT NULL,
    period_no   SMALLINT    NOT NULL,
    start_date  DATE        NOT NULL,
    end_date    DATE        NOT NULL,
    created_at  TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at  TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT uq_course_schedules UNIQUE (course_id, weekday, period_no, start_date),
    CONSTRAINT ck_course_schedules_weekday CHECK (weekday BETWEEN 1 AND 7),
    CONSTRAINT ck_course_schedules_period  CHECK (end_date >= start_date),
    CONSTRAINT fk_course_schedules_course FOREIGN KEY (course_id) REFERENCES courses (course_id) ON DELETE RESTRICT,
    CONSTRAINT fk_course_schedules_period FOREIGN KEY (period_no) REFERENCES periods (period_no) ON DELETE RESTRICT
);

-- =========================================================
-- 5.5 holidays（休業日）。他のテーブルと外部キーで結ばない
-- =========================================================
CREATE TABLE holidays (
    holiday_id   BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    holiday_date DATE         NOT NULL,
    name         VARCHAR(100),
    kind         holiday_kind NOT NULL,
    created_at   TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at   TIMESTAMPTZ  NOT NULL DEFAULT now(),
    CONSTRAINT uq_holidays_date UNIQUE (holiday_date)
);

-- =========================================================
-- 5.6 lesson_sessions（授業回）
-- =========================================================
CREATE TABLE lesson_sessions (
    lesson_session_id    BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    course_id            BIGINT           NOT NULL,
    schedule_id          BIGINT,
    session_date         DATE             NOT NULL,
    period_no            SMALLINT         NOT NULL,
    start_at             TIMESTAMPTZ      NOT NULL,
    end_at               TIMESTAMPTZ      NOT NULL,
    reception_status     reception_status NOT NULL DEFAULT 'NOT_STARTED',
    absence_processed_at TIMESTAMPTZ,
    created_at           TIMESTAMPTZ      NOT NULL DEFAULT now(),
    updated_at           TIMESTAMPTZ      NOT NULL DEFAULT now(),
    CONSTRAINT uq_lesson_sessions UNIQUE (course_id, session_date, period_no),
    CONSTRAINT fk_lesson_sessions_course   FOREIGN KEY (course_id)   REFERENCES courses (course_id)            ON DELETE RESTRICT,
    CONSTRAINT fk_lesson_sessions_schedule FOREIGN KEY (schedule_id) REFERENCES course_schedules (schedule_id) ON DELETE RESTRICT,
    CONSTRAINT fk_lesson_sessions_period   FOREIGN KEY (period_no)   REFERENCES periods (period_no)            ON DELETE RESTRICT
);
CREATE INDEX ix_lesson_sessions_date_period ON lesson_sessions (session_date, period_no);
CREATE INDEX ix_lesson_sessions_schedule ON lesson_sessions (schedule_id);

-- =========================================================
-- 7.1 registered_devices（登録端末）
-- =========================================================
CREATE TABLE registered_devices (
    registered_device_id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    student_id           BIGINT              NOT NULL,
    device_identifier    VARCHAR(255)        NOT NULL,
    registered_at        TIMESTAMPTZ         NOT NULL,
    usage_status         device_usage_status NOT NULL DEFAULT 'AVAILABLE',
    login_blocked        BOOLEAN             NOT NULL DEFAULT FALSE,
    deleted_at           TIMESTAMPTZ,
    created_at           TIMESTAMPTZ         NOT NULL DEFAULT now(),
    updated_at           TIMESTAMPTZ         NOT NULL DEFAULT now(),
    CONSTRAINT fk_registered_devices_student FOREIGN KEY (student_id) REFERENCES students (student_id) ON DELETE RESTRICT
);
-- 有効な登録端末は学生ごとに1台（BR-043）
CREATE UNIQUE INDEX uq_registered_devices_active_student ON registered_devices (student_id) WHERE deleted_at IS NULL;
-- 同じ端末を複数の学生が有効端末にできない（Q-12）
CREATE UNIQUE INDEX uq_registered_devices_active_identifier ON registered_devices (device_identifier) WHERE deleted_at IS NULL;

-- =========================================================
-- 4.2 auth_sessions（認証セッション）
-- =========================================================
CREATE TABLE auth_sessions (
    auth_session_id           VARCHAR(64)            PRIMARY KEY,
    account_id                BIGINT                 NOT NULL,
    registered_device_id      BIGINT,
    issued_at                 TIMESTAMPTZ            NOT NULL,
    expires_at                TIMESTAMPTZ            NOT NULL,
    revoked_at                TIMESTAMPTZ,
    revoked_reason            session_revoked_reason,
    client                    session_client         NOT NULL,
    last_used_at              TIMESTAMPTZ            NOT NULL,
    pending_device_identifier VARCHAR(255),
    csrf_token_hash           VARCHAR(64),
    CONSTRAINT fk_auth_sessions_account FOREIGN KEY (account_id)           REFERENCES accounts (account_id)                     ON DELETE RESTRICT,
    CONSTRAINT fk_auth_sessions_device  FOREIGN KEY (registered_device_id) REFERENCES registered_devices (registered_device_id) ON DELETE RESTRICT
);
CREATE INDEX ix_auth_sessions_account_revoked ON auth_sessions (account_id, revoked_at);

-- =========================================================
-- 6.1 attendances（出席情報）
-- =========================================================
CREATE TABLE attendances (
    attendance_id     BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    student_id        BIGINT            NOT NULL,
    lesson_session_id BIGINT            NOT NULL,
    attendance_status attendance_status NOT NULL DEFAULT 'UNREGISTERED',
    record_source     record_source     NOT NULL DEFAULT 'NONE',
    qr_registered_at  TIMESTAMPTZ,
    first_recorded_at TIMESTAMPTZ,
    last_updated_by   BIGINT,
    scan_distance_m   INT,
    version           INT               NOT NULL DEFAULT 1,
    created_at        TIMESTAMPTZ       NOT NULL DEFAULT now(),
    updated_at        TIMESTAMPTZ       NOT NULL DEFAULT now(),
    CONSTRAINT uq_attendances_student_lesson UNIQUE (student_id, lesson_session_id),
    CONSTRAINT fk_attendances_student         FOREIGN KEY (student_id)        REFERENCES students (student_id)               ON DELETE RESTRICT,
    CONSTRAINT fk_attendances_lesson_session  FOREIGN KEY (lesson_session_id) REFERENCES lesson_sessions (lesson_session_id) ON DELETE RESTRICT,
    CONSTRAINT fk_attendances_last_updated_by FOREIGN KEY (last_updated_by)   REFERENCES accounts (account_id)               ON DELETE RESTRICT
);
CREATE INDEX ix_attendances_lesson_status ON attendances (lesson_session_id, attendance_status);

-- =========================================================
-- 6.2 qr_sessions（QR発行セッション）
-- 発行者のロール（TEACHER / ADMIN）はアプリ側で検証する
-- =========================================================
CREATE TABLE qr_sessions (
    qr_session_id      BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    lesson_session_id  BIGINT            NOT NULL,
    issuer_account_id  BIGINT            NOT NULL,
    started_at         TIMESTAMPTZ       NOT NULL,
    ended_at           TIMESTAMPTZ,
    base_latitude      NUMERIC(9, 6)     NOT NULL,
    base_longitude     NUMERIC(9, 6)     NOT NULL,
    current_token      VARCHAR(64),
    current_issued_at  TIMESTAMPTZ,
    current_expires_at TIMESTAMPTZ,
    status             qr_session_status NOT NULL DEFAULT 'ACTIVE',
    created_at         TIMESTAMPTZ       NOT NULL DEFAULT now(),
    CONSTRAINT uq_qr_sessions_current_token UNIQUE (current_token),
    CONSTRAINT fk_qr_sessions_lesson_session FOREIGN KEY (lesson_session_id) REFERENCES lesson_sessions (lesson_session_id) ON DELETE RESTRICT,
    CONSTRAINT fk_qr_sessions_issuer         FOREIGN KEY (issuer_account_id) REFERENCES accounts (account_id)               ON DELETE RESTRICT
);
-- 授業回ごとに ACTIVE な発行セッションは最大1件（Q-06）
CREATE UNIQUE INDEX uq_qr_sessions_active_lesson ON qr_sessions (lesson_session_id) WHERE status = 'ACTIVE';

-- =========================================================
-- 7.2 device_change_requests（端末変更申請）
-- =========================================================
CREATE TABLE device_change_requests (
    device_change_request_id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    student_id               BIGINT           NOT NULL,
    old_device_id            BIGINT           NOT NULL,
    requester_account_id     BIGINT           NOT NULL,
    loss_type                device_loss_type NOT NULL,
    reason                   TEXT             NOT NULL,
    received_at              TIMESTAMPTZ      NOT NULL,
    review_result            review_status    NOT NULL DEFAULT 'PENDING',
    reviewer_account_id      BIGINT,
    reviewed_at              TIMESTAMPTZ,
    review_comment           TEXT,
    new_device_id            BIGINT,
    new_device_registered_at TIMESTAMPTZ,
    created_at               TIMESTAMPTZ      NOT NULL DEFAULT now(),
    updated_at               TIMESTAMPTZ      NOT NULL DEFAULT now(),
    CONSTRAINT fk_device_change_requests_student    FOREIGN KEY (student_id)           REFERENCES students (student_id)                     ON DELETE RESTRICT,
    CONSTRAINT fk_device_change_requests_old_device FOREIGN KEY (old_device_id)        REFERENCES registered_devices (registered_device_id) ON DELETE RESTRICT,
    CONSTRAINT fk_device_change_requests_requester  FOREIGN KEY (requester_account_id) REFERENCES accounts (account_id)                     ON DELETE RESTRICT,
    CONSTRAINT fk_device_change_requests_reviewer   FOREIGN KEY (reviewer_account_id)  REFERENCES accounts (account_id)                     ON DELETE RESTRICT,
    CONSTRAINT fk_device_change_requests_new_device FOREIGN KEY (new_device_id)        REFERENCES registered_devices (registered_device_id) ON DELETE RESTRICT
);
-- 未完了（審査中、または承認済みで新端末の登録待ち）の申請は学生ごとに最大1件（BR-050）
CREATE UNIQUE INDEX uq_device_change_requests_open_student ON device_change_requests (student_id)
    WHERE review_result = 'PENDING' OR (review_result = 'APPROVED' AND new_device_registered_at IS NULL);

-- =========================================================
-- 7.3 attendance_requests（出席修正申請）
-- =========================================================
CREATE TABLE attendance_requests (
    attendance_request_id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    student_id            BIGINT        NOT NULL,
    target_date           DATE          NOT NULL,
    request_type          request_type  NOT NULL,
    reason                TEXT          NOT NULL,
    request_status        review_status NOT NULL DEFAULT 'PENDING',
    submitted_at          TIMESTAMPTZ   NOT NULL,
    reviewer_account_id   BIGINT,
    reviewed_at           TIMESTAMPTZ,
    review_comment        TEXT,
    version               INT           NOT NULL DEFAULT 1,
    created_at            TIMESTAMPTZ   NOT NULL DEFAULT now(),
    updated_at            TIMESTAMPTZ   NOT NULL DEFAULT now(),
    CONSTRAINT fk_attendance_requests_student  FOREIGN KEY (student_id)          REFERENCES students (student_id) ON DELETE RESTRICT,
    CONSTRAINT fk_attendance_requests_reviewer FOREIGN KEY (reviewer_account_id) REFERENCES accounts (account_id) ON DELETE RESTRICT
);
CREATE INDEX ix_attendance_requests_student_date ON attendance_requests (student_id, target_date);
CREATE INDEX ix_attendance_requests_status_submitted ON attendance_requests (request_status, submitted_at);

-- =========================================================
-- 7.4 attendance_request_lessons（申請対象授業回）
-- =========================================================
CREATE TABLE attendance_request_lessons (
    attendance_request_id BIGINT            NOT NULL,
    lesson_session_id     BIGINT            NOT NULL,
    student_id            BIGINT            NOT NULL,
    is_pending            BOOLEAN           NOT NULL,
    status_before         attendance_status,
    status_after          attendance_status,
    CONSTRAINT pk_attendance_request_lessons PRIMARY KEY (attendance_request_id, lesson_session_id),
    CONSTRAINT fk_attendance_request_lessons_request FOREIGN KEY (attendance_request_id) REFERENCES attendance_requests (attendance_request_id) ON DELETE RESTRICT,
    CONSTRAINT fk_attendance_request_lessons_lesson  FOREIGN KEY (lesson_session_id)     REFERENCES lesson_sessions (lesson_session_id)         ON DELETE RESTRICT,
    CONSTRAINT fk_attendance_request_lessons_student FOREIGN KEY (student_id)            REFERENCES students (student_id)                       ON DELETE RESTRICT
);
-- 同じ学生・同じ授業回の審査中の申請は最大1件（BR-075）
CREATE UNIQUE INDEX uq_attendance_request_lessons_pending ON attendance_request_lessons (student_id, lesson_session_id) WHERE is_pending;
CREATE INDEX ix_attendance_request_lessons_lesson ON attendance_request_lessons (lesson_session_id);

-- =========================================================
-- 7.5 request_attachments（申請添付ファイル）
-- =========================================================
CREATE TABLE request_attachments (
    attachment_id         BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    attendance_request_id BIGINT       NOT NULL,
    storage_key           VARCHAR(500) NOT NULL,
    original_filename     VARCHAR(255) NOT NULL,
    mime_type             VARCHAR(100) NOT NULL,
    size_bytes            BIGINT       NOT NULL,
    uploaded_at           TIMESTAMPTZ  NOT NULL,
    CONSTRAINT fk_request_attachments_request FOREIGN KEY (attendance_request_id) REFERENCES attendance_requests (attendance_request_id) ON DELETE RESTRICT
);
CREATE INDEX ix_request_attachments_request ON request_attachments (attendance_request_id);

-- =========================================================
-- 8.1 audit_logs（操作履歴）。追記のみ
-- =========================================================
CREATE TABLE audit_logs (
    audit_log_id       BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    actor_type         actor_type  NOT NULL,
    actor_account_id   BIGINT,
    target_type        VARCHAR(30) NOT NULL,
    target_id          BIGINT      NOT NULL,
    action             VARCHAR(30) NOT NULL,
    occurred_at        TIMESTAMPTZ NOT NULL,
    value_before       JSONB,
    value_after        JSONB,
    reason             TEXT,
    related_request_id BIGINT,
    operation_key      VARCHAR(64),
    CONSTRAINT fk_audit_logs_actor FOREIGN KEY (actor_account_id) REFERENCES accounts (account_id) ON DELETE RESTRICT
);
CREATE INDEX ix_audit_logs_target ON audit_logs (target_type, target_id, occurred_at);

-- =========================================================
-- 8.2 operation_results（処理結果・再試行管理）
-- =========================================================
CREATE TABLE operation_results (
    operation_key  VARCHAR(64)             PRIMARY KEY,
    account_id     BIGINT                  NOT NULL,
    operation_type VARCHAR(30)             NOT NULL,
    target_type    VARCHAR(30),
    target_id      BIGINT,
    result_status  operation_result_status NOT NULL,
    result_payload JSONB,
    created_at     TIMESTAMPTZ             NOT NULL DEFAULT now(),
    completed_at   TIMESTAMPTZ,
    expires_at     TIMESTAMPTZ             NOT NULL,
    CONSTRAINT fk_operation_results_account FOREIGN KEY (account_id) REFERENCES accounts (account_id) ON DELETE RESTRICT
);
CREATE INDEX ix_operation_results_account_created ON operation_results (account_id, created_at);
CREATE INDEX ix_operation_results_expires ON operation_results (expires_at);

-- =========================================================
-- 8.3 code_labels（表示ラベル）。他のテーブルと外部キーで結ばない
-- =========================================================
CREATE TABLE code_labels (
    enum_type  VARCHAR(50) NOT NULL,
    code       VARCHAR(50) NOT NULL,
    label_ja   VARCHAR(50) NOT NULL,
    sort_order SMALLINT    NOT NULL,
    CONSTRAINT pk_code_labels PRIMARY KEY (enum_type, code)
);
