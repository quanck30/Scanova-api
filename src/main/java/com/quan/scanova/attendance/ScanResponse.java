package com.quan.scanova.attendance;

import java.time.Instant;

/*
      ファイル名：ScanResponse
      作成日：2026/12/10
      作成者：ディンビンクアン
 */
// B-01 の成功の応答（api.md 4.3）。「スキャン時の結果」（scan）と「今の出席状態」（current）を分けて返す
public record ScanResponse(
        // RECORDED（今回新しく登録した）／ALREADY_RECORDED（既に結果があり、上書きしなかった）
        String result,
        // QR で登録した結果。QR 登録がない（先生・管理者の結果だけ）ときは null
        Scan scan,
        Current current,
        Lesson lesson
) {

    // QR で登録した結果。status は PRESENT か LATE だけ
    public record Scan(AttendanceStatus status, String statusLabel, Instant recordedAt) {
    }

    // 今の出席状態（PRESENT／LATE／ABSENT／EXCUSED。UNREGISTERED は返さない）
    public record Current(AttendanceStatus status, String statusLabel) {
    }

    // 授業回。courseName は科目名
    public record Lesson(Long lessonSessionId, String courseName, Short periodNo, Instant startAt) {
    }
}
