package com.quan.scanova.audit;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import org.hibernate.annotations.Immutable;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;
import java.util.Map;

/*
      ファイル名：AuditLog
      作成日：2026/12/07
      作成者：ディンビンクアン
 */
// 操作履歴（audit_logs。db.md 8.1）。追記のみで、作った行は変えない（@Immutable で UPDATE を出さない）
// パスワード・トークン・不要な個人情報は入れない
@Getter
@Entity
@Immutable
@Table(name = "audit_logs")
public class AuditLog {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "audit_log_id")
    private Long auditLogId;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.NAMED_ENUM)
    @Column(name = "actor_type", nullable = false)
    private ActorType actorType;

    // 自動処理（SYSTEM）は NULL
    @Column(name = "actor_account_id")
    private Long actorAccountId;

    // ATTENDANCE / ATTENDANCE_REQUEST / DEVICE / DEVICE_CHANGE_REQUEST / LESSON_SESSION / ACCOUNT など
    @Column(name = "target_type", nullable = false)
    private String targetType;

    @Column(name = "target_id", nullable = false)
    private Long targetId;

    // 例：ATTENDANCE_EDIT / REQUEST_APPROVE / DEVICE_BLOCK / PASSWORD_CHANGE / DEVICE_REGISTER
    @Column(name = "action", nullable = false)
    private String action;

    @Column(name = "occurred_at", nullable = false)
    private Instant occurredAt;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "value_before")
    private Map<String, Object> valueBefore;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "value_after")
    private Map<String, Object> valueAfter;

    @Column(name = "reason")
    private String reason;

    @Column(name = "related_request_id")
    private Long relatedRequestId;

    // operation_results との対応（Idempotency-Key を使う API だけ）
    @Column(name = "operation_key")
    private String operationKey;

    /**
     * JPA が使うコンストラクタ。
     */
    protected AuditLog() {}

    /**
     * 利用者（actor_type = USER）の操作の履歴を作る。
     *
     * @param actorAccountId   操作したアカウント
     * @param targetType       対象種別（例：ACCOUNT・DEVICE）
     * @param targetId         対象ID
     * @param action           操作種別（例：PASSWORD_CHANGE・DEVICE_REGISTER）
     * @param valueBefore      変更前（なければ null）
     * @param valueAfter       変更後（なければ null）
     * @param reason           理由（なければ null）
     * @param relatedRequestId 関連申請ID（なければ null）
     * @param occurredAt       操作日時
     * @return 保存前の履歴
     */
    public static AuditLog byUser(Long actorAccountId, String targetType, Long targetId, String action,
                                  Map<String, Object> valueBefore, Map<String, Object> valueAfter,
                                  String reason, Long relatedRequestId, Instant occurredAt) {
        AuditLog log = new AuditLog();
        log.actorType = ActorType.USER;
        log.actorAccountId = actorAccountId;
        log.targetType = targetType;
        log.targetId = targetId;
        log.action = action;
        log.valueBefore = valueBefore;
        log.valueAfter = valueAfter;
        log.reason = reason;
        log.relatedRequestId = relatedRequestId;
        log.occurredAt = occurredAt;
        return log;
    }
}
