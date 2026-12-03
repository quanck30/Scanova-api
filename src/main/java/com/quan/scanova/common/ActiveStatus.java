package com.quan.scanova.common;

/*
      ファイル名：ActiveStatus
      作成日：2026/12/03
      作成者：ディンビンクアン
 */

// 利用状態（PostgreSQL の ENUM active_status。db.md 9.5）
// teachers.employment_status・classes.status・subjects.status・courses.status で使う
public enum ActiveStatus {
    ACTIVE,   // 利用中
    INACTIVE  // 利用停止（先生なら退職など）
}
