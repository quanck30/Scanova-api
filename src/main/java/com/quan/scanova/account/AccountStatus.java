package com.quan.scanova.account;

/*
      ファイル名：AccountStatus
      作成日：2026/12/03
      作成者：ディンビンクアン
 */

// アカウント状態（PostgreSQL の ENUM account_status。db.md 9.5）
// DISABLED にするのは管理者とシステム管理者だけ。学生・先生の利用停止は在籍・在職の状態で表す（db.md 4.1）
public enum AccountStatus {
    ACTIVE,   // 有効
    DISABLED  // 停止
}
