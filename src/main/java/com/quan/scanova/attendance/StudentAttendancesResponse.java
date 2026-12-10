package com.quan.scanova.attendance;

import com.quan.scanova.lesson.ReceptionStatus;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

/*
      ファイル名：StudentAttendancesResponse
      作成日：2026/12/10
      作成者：ディンビンクアン
 */
// B-02 自分の出席情報の応答（api.md 13.2）。一覧の形は 2.7（items・page・size・totalCount）
public record StudentAttendancesResponse(
        // 授業日の新しい順 → 時限の大きい順
        List<Item> items,
        int page,
        int size,
        long totalCount
) {

    // 1つの授業回の出席情報。記録元（recordSource）は返さない（学生の画面には要らないため）
    public record Item(
            Long attendanceId,
            Lesson lesson,
            // 出席状態（未登録・出席・遅刻・欠席・公欠）
            AttendanceStatus status,
            String statusLabel,
            // 受付状態（未実施・受付中・受付終了）
            ReceptionStatus receptionStatus,
            String receptionStatusLabel,
            // QR で登録した時刻（QR 以外は null）
            Instant qrRegisteredAt,
            // この授業回のいちばん新しい出席修正申請。なければ null
            Request request
    ) {
    }

    // 授業回
    public record Lesson(
            Long lessonSessionId,
            LocalDate sessionDate,
            Short periodNo,
            Instant startAt,
            // 科目名
            String courseName,
            // 担当先生の氏名（例：山田 太郎）。「先生」は画面で付ける
            String teacherName
    ) {
    }

    // 出席修正申請の概要
    public record Request(
            Long attendanceRequestId,
            // EXCUSED_ABSENCE（公欠）／TRANSPORT_DELAY（交通機関遅延）
            String requestType,
            String requestTypeLabel,
            // PENDING（審査中）／APPROVED（承認済み）／REJECTED（却下）
            String status,
            String statusLabel
    ) {
    }
}
