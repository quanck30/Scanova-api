package com.quan.scanova.qr;

/*
      ファイル名：QrSessionStatus
      作成日：2026/12/10
      作成者：ディンビンクアン
 */

// QR 発行セッションの状態（PostgreSQL の ENUM qr_session_status。db.md 9.5）
public enum QrSessionStatus {
    ACTIVE, // 発行中
    ENDED   // 受付終了で終わった
}
