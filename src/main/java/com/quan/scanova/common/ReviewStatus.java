package com.quan.scanova.common;

/*
      ファイル名：ReviewStatus
      作成日：2026/12/03
      作成者：ディンビンクアン
 */

// 審査結果（PostgreSQL の ENUM review_status。db.md 9.5）
// device_change_requests.review_result・attendance_requests.request_status で使う
public enum ReviewStatus {
    PENDING,   // 審査中
    APPROVED,  // 承認済み
    REJECTED   // 却下
}
