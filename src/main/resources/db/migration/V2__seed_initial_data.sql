-- Scanova 初期データ：時限マスタ・表示ラベル・システム管理者 SA001

-- =========================================================
-- accounts.first_failed_at（db.md 4.1。2026-11-23 追加）
-- 今数えているログイン失敗の1回目の時刻。15分を過ぎていたら1回目として数え直す（api.md 9.3）
-- =========================================================
ALTER TABLE accounts ADD COLUMN first_failed_at TIMESTAMPTZ;

-- =========================================================
-- 時限マスタ（BR-086、db.md 5.3）。1日5時限、全クラス共通。画面からは変更しない
-- =========================================================
INSERT INTO periods (period_no, start_time, end_time) VALUES
    (1, '09:15', '10:45'),
    (2, '11:00', '12:30'),
    (3, '13:30', '15:00'),
    (4, '15:15', '16:45'),
    (5, '17:00', '18:30');

-- =========================================================
-- 表示ラベル（db.md 8.3、API設計 2.1）
-- =========================================================
INSERT INTO code_labels (enum_type, code, label_ja, sort_order) VALUES
    ('attendance_status', 'UNREGISTERED', '未登録', 1),
    ('attendance_status', 'PRESENT',      '出席',   2),
    ('attendance_status', 'LATE',         '遅刻',   3),
    ('attendance_status', 'ABSENT',       '欠席',   4),
    ('attendance_status', 'EXCUSED',      '公欠',   5),

    ('record_source', 'NONE',             'なし',         1),
    ('record_source', 'QR',               'QR',           2),
    ('record_source', 'TEACHER',          '先生',         3),
    ('record_source', 'REQUEST_APPROVAL', '申請承認',     4),
    ('record_source', 'ADMIN_DIRECT',     '公欠登録',     5),
    ('record_source', 'ADMIN_CANCEL',     '公欠取り消し', 6),
    ('record_source', 'AUTO_ABSENT',      '自動欠席',     7),

    ('review_status', 'PENDING',  '審査中',   1),
    ('review_status', 'APPROVED', '承認済み', 2),
    ('review_status', 'REJECTED', '却下',     3),

    ('request_type', 'EXCUSED_ABSENCE', '公欠',         1),
    ('request_type', 'TRANSPORT_DELAY', '交通機関遅延', 2),

    ('device_usage_status', 'AVAILABLE',   '利用可',       1),
    ('device_usage_status', 'UNAVAILABLE', '端末利用不可', 2),

    ('reception_status', 'NOT_STARTED', '未実施',   1),
    ('reception_status', 'OPEN',        '受付中',   2),
    ('reception_status', 'CLOSED',      '受付終了', 3),

    ('account_role', 'STUDENT',      '学生',           1),
    ('account_role', 'TEACHER',      '先生',           2),
    ('account_role', 'ADMIN',        '管理者',         3),
    ('account_role', 'SYSTEM_ADMIN', 'システム管理者', 4),

    ('account_status', 'ACTIVE',   '有効', 1),
    ('account_status', 'DISABLED', '停止', 2),

    ('active_status', 'ACTIVE',   '利用中',   1),
    ('active_status', 'INACTIVE', '利用停止', 2),

    ('enrollment_status', 'ENROLLED',  '在籍', 1),
    ('enrollment_status', 'WITHDRAWN', '退学', 2),
    ('enrollment_status', 'GRADUATED', '卒業', 3),

    ('holiday_kind', 'NATIONAL_HOLIDAY', '祝日',         1),
    ('holiday_kind', 'SCHOOL_HOLIDAY',   '学校の休業日', 2),
    ('holiday_kind', 'OTHER',            'その他',       3),

    ('device_loss_type', 'LOST',   '紛失',   1),
    ('device_loss_type', 'BROKEN', '故障',   2),
    ('device_loss_type', 'OTHER',  'その他', 3),

    -- DB の ENUM ではなく、API が review_result と new_device_registered_at から作る値（db.md 8.3）
    ('device_change_progress', 'PENDING',        '審査中',           1),
    ('device_change_progress', 'WAITING_DEVICE', '新端末の登録待ち', 2),
    ('device_change_progress', 'COMPLETED',      '完了',             3),

    -- セッションの状態。DB の ENUM ではなく、API A-01・A-03 がセッションから作る値（db.md 8.3、api.md 9.3。2026-11-23 追加）
    ('next_action', 'CHANGE_PASSWORD', 'パスワードの設定が必要', 1),
    ('next_action', 'REGISTER_DEVICE', '端末の登録が必要',       2),
    ('next_action', 'NONE',            '通常',                   3);

-- =========================================================
-- システム管理者 SA001（BR-089）
-- password_hash はどのパスワードとも一致しない値（BCrypt の形式ではないため照合は必ず失敗する）。
-- 運用開始時に DB の直接操作で仮パスワードのハッシュを設定する（パスワードはリポジトリに置かない）。
-- =========================================================
INSERT INTO accounts (login_id, password_hash, role, status, must_change_password)
VALUES ('SA001', '!LOCKED-SET-PASSWORD-BY-DB-OPERATION', 'SYSTEM_ADMIN', 'ACTIVE', TRUE);
