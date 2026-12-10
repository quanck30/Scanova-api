package com.quan.scanova.attendance;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/*
      ファイル名：ScanRequest
      作成日：2026/12/10
      作成者：ディンビンクアン
 */
// B-01 QR読取・出席登録のリクエストボディ（api.md 4.2.2）
// 位置の不足・不正は BAD_REQUEST ではなく LOCATION_UNAVAILABLE（検証順序の8）なので、ScanService で確かめる
public record ScanRequest(

        // 読み取った QR の内容そのまま（例：scanova:v1:…）。qr_sessions.current_token は VARCHAR(64)
        @NotBlank(message = "必須です")
        @Size(max = 64, message = "64文字以内で送ってください")
        String qrCode,

        Location location
) {

    // 学生の位置。精度は送らない（api.md 4.2）
    public record Location(
            // 緯度（−90〜90）
            Double latitude,
            // 経度（−180〜180）
            Double longitude,
            // 模擬位置（位置偽装）が検出されたか。true なら LOCATION_MOCKED
            Boolean isMock
    ) {
    }
}
