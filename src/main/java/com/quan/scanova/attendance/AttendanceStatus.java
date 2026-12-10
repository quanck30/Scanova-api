package com.quan.scanova.attendance;

/*
      ファイル名：AttendanceStatus
      作成日：2026/12/10
      作成者：ディンビンクアン
 */

// 出席状態（PostgreSQL の ENUM attendance_status。db.md 9.5）
public enum AttendanceStatus {
    UNREGISTERED, // 未登録（授業回の生成時の値）
    PRESENT,      // 出席
    LATE,         // 遅刻
    ABSENT,       // 欠席
    EXCUSED       // 公欠
}
