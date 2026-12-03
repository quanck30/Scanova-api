package com.quan.scanova.auth;

/*
      ファイル名：SessionClient
      作成日：2026/12/03
      作成者：ディンビンクアン
 */

// 利用元（PostgreSQL の ENUM session_client。db.md 4.2・9.5）
// APP：学生アプリ（Authorization: Bearer）／WEB：先生・管理者・システム管理者の Web（Cookie SCANOVA_SESSION＋CSRF トークン）
public enum SessionClient {
    APP,  // 学生アプリ
    WEB   // Web（先生・管理者・システム管理者）
}
