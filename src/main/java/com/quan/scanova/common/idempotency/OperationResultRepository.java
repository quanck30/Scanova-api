package com.quan.scanova.common.idempotency;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;

/*
      ファイル名：OperationResultRepository
      作成日：2026/12/10
      作成者：ディンビンクアン
 */
public interface OperationResultRepository extends JpaRepository<OperationResult, String> {

    /**
     * Idempotency-Key の処理を始める印（PROCESSING）を付ける（api.md 2.5）。
     * キーがまだない、保持期限が切れている、または同じアカウントの FAILED（改めて検証する）なら、この呼び出しが処理を受け持ち 1 を返す。
     * 処理中・成功済み・他のアカウントのキーなら何もせず 0 を返す。1つの文で行うので、同時に送られても受け持つのは1つだけ。
     *
     * @param operationKey  Idempotency-Key
     * @param accountId     操作したアカウントID
     * @param operationType 操作種別（例：QR_REGISTER）
     * @param now           今の時刻
     * @param expiresAt     保持期限（今から24時間）
     * @return 受け持ったら 1、そうでなければ 0
     */
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query(value = """
            INSERT INTO operation_results (operation_key, account_id, operation_type, result_status, created_at, expires_at)
            VALUES (:operationKey, :accountId, :operationType, 'PROCESSING', :now, :expiresAt)
            ON CONFLICT (operation_key) DO UPDATE
               SET account_id = EXCLUDED.account_id, operation_type = EXCLUDED.operation_type,
                   target_type = NULL, target_id = NULL, result_status = 'PROCESSING', result_payload = NULL,
                   created_at = EXCLUDED.created_at, completed_at = NULL, expires_at = EXCLUDED.expires_at
             WHERE operation_results.expires_at <= :now
                OR (operation_results.result_status = 'FAILED' AND operation_results.account_id = :accountId)
            """, nativeQuery = true)
    int claim(@Param("operationKey") String operationKey, @Param("accountId") Long accountId,
              @Param("operationType") String operationType, @Param("now") Instant now,
              @Param("expiresAt") Instant expiresAt);

    /**
     * 処理の成功を記録する（SUCCEEDED と返した応答）。業務の更新と同じトランザクションで呼ぶ。
     *
     * @param operationKey Idempotency-Key
     * @param targetType   対象種別（例：ATTENDANCE）
     * @param targetId     対象ID
     * @param payload      返した応答（JSON）
     * @param now          完了した時刻
     * @return 更新した行の数
     */
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query(value = """
            UPDATE operation_results
               SET result_status = 'SUCCEEDED', target_type = :targetType, target_id = :targetId,
                   result_payload = CAST(:payload AS jsonb), completed_at = :now
             WHERE operation_key = :operationKey AND result_status = 'PROCESSING'
            """, nativeQuery = true)
    int succeed(@Param("operationKey") String operationKey, @Param("targetType") String targetType,
                @Param("targetId") Long targetId, @Param("payload") String payload, @Param("now") Instant now);

    /**
     * 処理の失敗（エラーで終わった）を記録する。同じキーで再送されたら改めて検証する（api.md 2.5）。
     *
     * @param operationKey Idempotency-Key
     * @param now          失敗した時刻
     * @return 更新した行の数
     */
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query(value = """
            UPDATE operation_results SET result_status = 'FAILED', completed_at = :now
             WHERE operation_key = :operationKey AND result_status = 'PROCESSING'
            """, nativeQuery = true)
    int fail(@Param("operationKey") String operationKey, @Param("now") Instant now);
}
