package com.quan.scanova.audit;

/*
      ファイル名：ActorType
      作成日：2026/12/07
      作成者：ディンビンクアン
 */

// 操作者の種別（PostgreSQL の ENUM actor_type。db.md 8.1・9.5）
public enum ActorType {
    USER,   // 利用者の操作（actor_account_id に操作したアカウント）
    SYSTEM  // 自動処理（自動欠席など。actor_account_id は NULL）
}
