package com.quan.scanova.student;

/*
      ファイル名：EnrollmentStatus
      作成日：2026/12/03
      作成者：ディンビンクアン
 */

// 在籍状態（PostgreSQL の ENUM enrollment_status。db.md 4.3・9.5）。ENROLLED 以外はログインできない（api.md 9.3）
public enum EnrollmentStatus {
    ENROLLED,   // 在籍
    WITHDRAWN,  // 退学
    GRADUATED   // 卒業
}
