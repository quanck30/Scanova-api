package com.quan.scanova.qr;

import java.time.Instant;
import java.time.LocalDate;

/*
      ファイル名：QrSessionResponse
      作成日：2026/12/10
      作成者：ディンビンクアン
 */
// QR 発行セッションの応答（api.md 5.2）。C-01・C-02（後で C-03・E-01 の qr.updated）で同じ形を返す
// 教室に投影する画面（W-004）で使うので、学生の個人情報は入れない
public record QrSessionResponse(
        Long qrSessionId,
        // ACTIVE（発行中）／ENDED（受付終了で終了）
        QrSessionStatus status,
        // 授業回の受付状態（OPEN／CLOSED）と日本語ラベル
        String receptionStatus,
        String receptionStatusLabel,
        // 表示する QR の内容。ENDED のときは null
        String qrCode,
        // 今の QR を作った時刻
        Instant issuedAt,
        // 今の QR の有効期限（次の自動更新の時刻）。ENDED のときは null
        Instant expiresAt,
        // 手動再発行（C-03）ができるようになる時刻（issuedAt＋30秒）。ENDED のときは null
        Instant reissueAvailableAt,
        // 受付開始の時刻（授業開始20分前。api.md 2.9）
        Instant receptionOpensAt,
        // 受付終了の時刻（授業開始21分後）
        Instant receptionClosesAt,
        // 応答を作ったときのサーバー時刻（画面が PC の時計のずれを直して残り時間を数えるため）
        Instant serverTime,
        Lesson lesson
) {

    // 授業回の情報
    public record Lesson(
            Long lessonSessionId,
            // 科目名
            String courseName,
            // クラス名
            String className,
            LocalDate sessionDate,
            Short periodNo,
            Instant startAt
    ) {
    }
}
