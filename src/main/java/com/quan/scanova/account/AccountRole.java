package com.quan.scanova.account;

/*
      ファイル名：AccountRole
      作成日：2026/12/03
      作成者：ディンビンクアン
 */

// ロール（PostgreSQL の ENUM account_role。db.md 9.5）。値の名前は DB の値と同じにする
// エンティティでは @Enumerated(EnumType.STRING) と @JdbcTypeCode(SqlTypes.NAMED_ENUM) を付けて、DB の ENUM 型として読み書きする
public enum AccountRole {
    STUDENT,      // 学生（アプリだけでログイン）
    TEACHER,      // 先生（Web だけ）
    ADMIN,        // 管理者＝事務の業務担当者（Web だけ）
    SYSTEM_ADMIN  // システム管理者＝管理者のアカウントだけを管理する（Web だけ。A と J の API だけ）
}
