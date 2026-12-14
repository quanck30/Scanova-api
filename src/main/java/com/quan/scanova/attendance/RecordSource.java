package com.quan.scanova.attendance;

/*
      ファイル名：RecordSource
      作成日：2026/12/10
      作成者：ディンビンクアン
 */

// 記録元（PostgreSQL の ENUM record_source。db.md 9.5）。今の出席状態を最後に決めた操作
public enum RecordSource {
    NONE,             // まだ何も記録していない
    QR,               // QR 読取（B-01）
    TEACHER,          // 先生の登録・修正（D-03）
    REQUEST_APPROVAL, // 申請の承認（G-04）
    ADMIN_DIRECT,     // 管理者の公欠直接登録（G-05）
    ADMIN_CANCEL,     // 管理者の公欠取り消し（G-08）
    AUTO_ABSENT       // 受付終了時の自動欠席
}
