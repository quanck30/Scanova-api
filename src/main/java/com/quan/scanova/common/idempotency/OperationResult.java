package com.quan.scanova.common.idempotency;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import org.hibernate.annotations.Immutable;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;
import java.util.Map;

/*
      ファイル名：OperationResult
      作成日：2026/12/10
      作成者：ディンビンクアン
 */
// 処理結果（operation_results。db.md 8.2）。Idempotency-Key ごとに返した結果を持ち、同じキーの再送で二度処理しない（BR-081）
// 書き込みは同時の再送に備えて OperationResultRepository の SQL（claim・succeed・fail）だけで行い、このクラスは読むだけ
@Getter
@Entity
@Immutable
@Table(name = "operation_results")
public class OperationResult {

    @Id
    @Column(name = "operation_key")
    private String operationKey;

    @Column(name = "account_id", nullable = false)
    private Long accountId;

    // QR_REGISTER / ATTENDANCE_EDIT / REQUEST_REVIEW など
    @Column(name = "operation_type", nullable = false)
    private String operationType;

    @Column(name = "target_type")
    private String targetType;

    @Column(name = "target_id")
    private Long targetId;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.NAMED_ENUM)
    @Column(name = "result_status", nullable = false)
    private OperationResultStatus resultStatus;

    // 返した応答
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "result_payload")
    private Map<String, Object> resultPayload;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "completed_at")
    private Instant completedAt;

    @Column(name = "expires_at", nullable = false)
    private Instant expiresAt;

    /**
     * JPA が使うコンストラクタ。
     */
    protected OperationResult() {}
}
