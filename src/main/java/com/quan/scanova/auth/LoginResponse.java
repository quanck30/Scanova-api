package com.quan.scanova.auth;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.quan.scanova.account.AccountRole;
import com.quan.scanova.device.DeviceUsageStatus;

import java.time.Instant;

/*
      ファイル名：LoginResponse
      作成日：2026/12/03
      作成者：ディンビンクアン
 */
// A-01 ログイン・A-03 ログイン状態の取得の応答（api.md 9.3・9.5）
public record LoginResponse(

        // アプリだけ。以後 Authorization: Bearer で送る値。Web と A-03 では返さない（null のときは項目ごと出さない）
        @JsonInclude(JsonInclude.Include.NON_NULL)
        String sessionToken,

        // Web だけ。更新系の API で X-CSRF-Token に付ける値（null のときは項目ごと出さない）
        @JsonInclude(JsonInclude.Include.NON_NULL)
        String csrfToken,

        // 今の有効期限（JSON では +09:00 付き。JacksonConfig）
        Instant expiresAt,

        // 次に何をするか。画面の移り先はコードで決め、ラベルは案内の表示に使う
        NextAction nextAction,
        String nextActionLabel,

        User user,

        // 学生で、端末が登録済みのときだけ。それ以外は null
        Device device
) {

    // ログインした利用者。システム管理者はプロフィールがないので lastName・firstName は null
    public record User(
            Long accountId,
            String loginId,
            AccountRole role,
            String roleLabel,
            String lastName,
            String firstName
    ) {
    }

    // 学生の登録端末の利用状態。アプリは UNAVAILABLE（端末利用不可）のときに案内を出す
    public record Device(
            DeviceUsageStatus usageStatus,
            String usageStatusLabel
    ) {
    }
}
