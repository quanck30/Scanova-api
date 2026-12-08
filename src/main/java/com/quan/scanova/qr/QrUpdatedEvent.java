package com.quan.scanova.qr;

import java.time.Instant;

/*
      ファイル名：QrUpdatedEvent
      作成日：2026/12/08
      作成者：ディンビンクアン
 */

/**
 * QRを作った（発行開始・自動更新・手動再発行）、または受付を終了したことを表すイベント。
 * status は QrService を実装するときに ENUM に置き換える。
 *
 * @param lessonSessionId   授業回ID
 * @param qrSessionId       QR発行セッションID
 * @param status            受付状態（ACTIVE・CLOSED など）
 * @param qrCode            現在のQRの内容（受付終了なら null）
 * @param issuedAt          発行日時
 * @param expiresAt         有効期限（受付終了なら null）
 * @param receptionClosesAt 受付終了の時刻
 */
public record QrUpdatedEvent (
        long lessonSessionId,
        long qrSessionId,
        String status,
        String qrCode,
        Instant issuedAt,
        Instant expiresAt,
        Instant receptionClosesAt
){ }
