package com.quan.scanova.common.idempotency;

/*
      ファイル名：OperationResultStatus
      作成日：2026/12/10
      作成者：ディンビンクアン
 */

// 処理状況（PostgreSQL の ENUM operation_result_status。db.md 9.5）
public enum OperationResultStatus {
    PROCESSING, // 処理中
    SUCCEEDED,  // 成功（同じキーの再送には保存した結果を返す）
    FAILED      // 失敗（同じキーの再送は改めて検証する）
}
