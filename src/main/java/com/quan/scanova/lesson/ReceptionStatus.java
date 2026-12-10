package com.quan.scanova.lesson;

/*
      ファイル名：ReceptionStatus
      作成日：2026/12/10
      作成者：ディンビンクアン
 */

// 出席受付状態（PostgreSQL の ENUM reception_status。db.md 9.5。BR-010）
public enum ReceptionStatus {
    NOT_STARTED, // 未実施
    OPEN,        // 受付中（授業開始20分前から）
    CLOSED       // 受付終了（授業開始21分後から）
}
