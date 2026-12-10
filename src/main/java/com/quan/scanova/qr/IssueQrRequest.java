package com.quan.scanova.qr;

/*
      ファイル名：IssueQrRequest
      作成日：2026/12/10
      作成者：ディンビンクアン
 */
// C-01 発行開始のリクエストボディ（api.md 5.3）
// 位置がない・値が不正なときは BAD_REQUEST ではなく LOCATION_UNAVAILABLE にする（検証順序の6。api.md 5.7）
// そのため {@code @Valid} は付けず、QrSessionService で確かめる（発行中のセッションがあれば位置は見ずに 200 を返すため）
public record IssueQrRequest(Location location) {

    // 発行者の Web 端末の位置。精度は送らない（api.md 5.3）
    public record Location(
            // 緯度（−90〜90）
            Double latitude,
            // 経度（−180〜180）
            Double longitude
    ) {
    }
}
