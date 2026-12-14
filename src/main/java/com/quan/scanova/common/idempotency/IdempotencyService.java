package com.quan.scanova.common.idempotency;

import com.quan.scanova.common.error.ApiException;
import com.quan.scanova.common.error.ErrorCode;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.ObjectMapper;

import java.time.Duration;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;

/*
      ファイル名：IdempotencyService
      作成日：2026/12/10
      作成者：ディンビンクアン
 */
// Idempotency-Key の扱い（api.md 2.5・db.md 8.2）。B-01・B-04・D-03・G-04・G-05・G-07・G-08 で使う
// 1. begin：処理を始める前に PROCESSING を付ける（別トランザクションですぐ確定し、同時の再送から見えるようにする）
//    成功済みなら保存した応答を返す。処理中なら OPERATION_IN_PROGRESS
// 2. succeed：業務の更新と同じトランザクションで SUCCEEDED と応答を保存する
// 3. fail：エラーで終わったら FAILED にする（同じキーで再送されたら改めて検証する）
@Service
public class IdempotencyService {

    // 保持期間は24時間（api.md 2.5）
    private static final Duration RETENTION = Duration.ofHours(24);

    private final OperationResultRepository operationResultRepository;
    private final ObjectMapper objectMapper;

    /**
     * サービスを作る。
     *
     * @param operationResultRepository 処理結果
     * @param objectMapper              応答を JSON にする
     */
    public IdempotencyService(OperationResultRepository operationResultRepository, ObjectMapper objectMapper) {
        this.operationResultRepository = operationResultRepository;
        this.objectMapper = objectMapper;
    }

    /**
     * 処理を始める。このキーをこの呼び出しが受け持てば空を返し、呼び出し側が処理する。
     * 成功済みのキーなら、その処理結果を返す（呼び出し側は保存した応答を返す）。
     * 処理中のキーなら OPERATION_IN_PROGRESS。他のアカウントのキーなら BAD_REQUEST（キーはアカウントごと）。
     *
     * @param operationKey  Idempotency-Key
     * @param accountId     操作したアカウントID
     * @param operationType 操作種別（例：QR_REGISTER）
     * @param now           今の時刻
     * @return 成功済みならその処理結果。受け持ったら空
     */
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public Optional<OperationResult> begin(String operationKey, Long accountId, String operationType, Instant now) {
        if (operationResultRepository.claim(operationKey, accountId, operationType, now, now.plus(RETENTION)) == 1) {
            return Optional.empty();
        }
        OperationResult existing = operationResultRepository.findById(operationKey).orElseThrow();
        if (!existing.getAccountId().equals(accountId)) {
            throw new ApiException(ErrorCode.BAD_REQUEST, "Idempotency-Key を作り直してください");
        }
        if (existing.getResultStatus() == OperationResultStatus.PROCESSING) {
            throw new ApiException(ErrorCode.OPERATION_IN_PROGRESS);
        }
        return Optional.of(existing);
    }

    /**
     * 処理の成功と返す応答を保存する。業務の更新と同じトランザクションで呼ぶ（一部だけ確定しないように）。
     *
     * @param operationKey Idempotency-Key
     * @param targetType   対象種別（例：ATTENDANCE）
     * @param targetId     対象ID
     * @param response     返す応答
     * @param now          完了した時刻
     */
    @Transactional(propagation = Propagation.MANDATORY)
    public void succeed(String operationKey, String targetType, Long targetId, Object response, Instant now) {
        operationResultRepository.succeed(operationKey, targetType, targetId,
                objectMapper.writeValueAsString(response), now);
    }

    /**
     * 処理がエラーで終わったことを記録する。業務のトランザクションは巻き戻るので、別トランザクションで確定する。
     *
     * @param operationKey Idempotency-Key
     * @param now          失敗した時刻
     */
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void fail(String operationKey, Instant now) {
        operationResultRepository.fail(operationKey, now);
    }

    /**
     * 保存した応答を Map で返す（呼び出し側が一部を最新にして返すため）。
     *
     * @param result 成功済みの処理結果
     * @return 保存した応答の写し
     */
    public Map<String, Object> payloadOf(OperationResult result) {
        return new LinkedHashMap<>(result.getResultPayload());
    }
}
