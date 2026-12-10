package com.quan.scanova.common.idempotency;

import org.springframework.data.jpa.repository.JpaRepository;

import java.time.Instant;
import java.util.Optional;

/*
      ファイル名：OperationResultRepository
      作成日：2026/12/10
      作成者：ディンビンクアン
 */
public interface OperationResultRepository extends JpaRepository<OperationResult, String> {

    /**
     * そのアカウントの、保持期限内の処理結果を Idempotency-Key で探す（api.md 2.5）。
     *
     * @param operationKey Idempotency-Key
     * @param accountId    操作したアカウントID（キーはアカウントごとに管理する）
     * @param now          今の時刻（これより後に期限が切れるものだけ）
     * @return 処理結果。なければ空
     */
    Optional<OperationResult> findByOperationKeyAndAccountIdAndExpiresAtAfter(
            String operationKey, Long accountId, Instant now);
}
