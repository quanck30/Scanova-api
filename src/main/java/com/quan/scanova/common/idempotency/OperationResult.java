package com.quan.scanova.common.idempotency;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.PostLoad;
import jakarta.persistence.PostPersist;
import jakarta.persistence.Table;
import jakarta.persistence.Transient;
import lombok.AccessLevel;
import lombok.Getter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import org.springframework.data.domain.Persistable;

import java.time.Duration;
import java.time.Instant;
import java.util.Map;

/*
      ファイル名：OperationResult
      作成日：2026/12/10
      作成者：ディンビンクアン
 */
// 処理結果（operation_results。db.md 8.2）。Idempotency-Key ごとに返した結果を持ち、同じキーの再送で二度処理しない（BR-081）
// 主キー（operation_key）はクライアントが作るので、save() が SELECT してから merge しないよう Persistable で「新しい行」と伝える
@Getter
@Entity
@Table(name = "operation_results")
public class OperationResult implements Persistable<String> {

    // 保持期間は24時間（api.md 2.5）
    private static final Duration RETENTION = Duration.ofHours(24);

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

    // まだ DB にない行なら true（Persistable#isNew で使う）
    @Transient
    @Getter(AccessLevel.NONE)
    private boolean newRow;

    /**
     * JPA が使うコンストラクタ。
     */
    protected OperationResult() {}

    /**
     * 成功した操作の結果を作る。保持期限は今から24時間。
     *
     * @param operationKey  Idempotency-Key
     * @param accountId     操作したアカウントID
     * @param operationType 操作種別（例：QR_REGISTER）
     * @param targetType    対象種別（例：ATTENDANCE）
     * @param targetId      対象ID
     * @param payload       返した応答
     * @param now           処理を終えた時刻
     * @return 保存前の処理結果（SUCCEEDED）
     */
    public static OperationResult succeeded(String operationKey, Long accountId, String operationType,
                                            String targetType, Long targetId,
                                            Map<String, Object> payload, Instant now) {
        OperationResult result = new OperationResult();
        result.operationKey = operationKey;
        result.accountId = accountId;
        result.operationType = operationType;
        result.targetType = targetType;
        result.targetId = targetId;
        result.resultStatus = OperationResultStatus.SUCCEEDED;
        result.resultPayload = payload;
        result.createdAt = now;
        result.completedAt = now;
        result.expiresAt = now.plus(RETENTION);
        result.newRow = true;
        return result;
    }

    /**
     * 主キー（Idempotency-Key）を返す。
     *
     * @return operation_key
     */
    @Override
    public String getId() {
        return operationKey;
    }

    /**
     * まだ DB にない行かを返す。true なら save() は INSERT だけを行う。
     *
     * @return succeeded() で作って保存前なら true
     */
    @Override
    public boolean isNew() {
        return newRow;
    }

    /**
     * 保存した後・DB から読んだ後は、既にある行として扱う。
     */
    @PostPersist
    @PostLoad
    void markNotNew() {
        newRow = false;
    }
}
