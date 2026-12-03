package com.quan.scanova.device;

/*
      ファイル名：DeviceUsageStatus
      作成日：2026/12/03
      作成者：ディンビンクアン
 */

// 端末の利用状態（PostgreSQL の ENUM device_usage_status。db.md 7.1・9.5）
// UNAVAILABLE（端末利用不可）でもログインはできる。止まるのは QR 登録だけ（BR-052・api.md 9.3）
public enum DeviceUsageStatus {
    AVAILABLE,   // 利用可
    UNAVAILABLE  // 端末利用不可（先生が設定。一時的に使えないとき）
}
