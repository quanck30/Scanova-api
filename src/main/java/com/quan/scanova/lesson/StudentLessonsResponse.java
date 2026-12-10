package com.quan.scanova.lesson;

import com.quan.scanova.attendance.AttendanceStatus;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

/*
      ファイル名：StudentLessonsResponse
      作成日：2026/12/10
      作成者：ディンビンクアン
 */
// B-03 指定日の自分の授業回の応答（api.md 13.3）。その日の全件（最大5時限）を返し、ページ分けしない
public record StudentLessonsResponse(
        LocalDate date,
        // 時限の順
        List<Item> items
) {

    // 1つの授業回
    public record Item(
            Long lessonSessionId,
            Short periodNo,
            Instant startAt,
            Instant endAt,
            // 科目名
            String courseName,
            // 担当先生の氏名（例：山田 太郎）。「先生」は画面で付ける
            String teacherName,
            Long attendanceId,
            // 今の出席状態
            AttendanceStatus status,
            String statusLabel,
            // 受付状態（未実施・受付中・受付終了）
            ReceptionStatus receptionStatus,
            String receptionStatusLabel,
            // 受付開始（開始20分前）・受付終了（開始21分後）の時刻
            Instant receptionOpensAt,
            Instant receptionClosesAt,
            // この授業回を出席修正申請の対象にできるか
            boolean requestable,
            // requestable = false の理由：PENDING_REQUEST（審査中の申請がある）／ALREADY_EXCUSED（もう公欠）。申請できるときは null
            String notRequestableReason
    ) {
    }
}
