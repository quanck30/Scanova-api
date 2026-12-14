package com.quan.scanova.auth;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/*
      ファイル名：LoginRequest
      作成日：2026/12/03
      作成者：ディンビンクアン
 */
// A-01 ログインのリクエストボディ（api.md 9.3）
// 形の検証は Controller の {@code @Valid} で行い、外れたら GlobalExceptionHandler が BAD_REQUEST（details に項目ごとの理由）を返す
// 「アプリなのに deviceIdentifier がない」は2つの項目にまたがるので、ここではなく AuthService で確かめる（検証順序の1）
public record LoginRequest(

        // ログインID（25001・TC001・TA001・SA001 など）。accounts.login_id は VARCHAR(50)
        @NotBlank(message = "必須です")
        @Size(max = 50, message = "50文字以内で入力してください")
        String loginId,

        // パスワード（仮パスワードを含む）
        @NotBlank(message = "必須です")
        String password,

        // APP（学生アプリ）／WEB。ほかの値は JSON を読む段階で BAD_REQUEST になる
        @NotNull(message = "必須です")
        SessionClient client,

        // 端末識別情報（ANDROID_ID）。アプリだけ必須。registered_devices.device_identifier は VARCHAR(255)
        @Size(max = 255, message = "255文字以内で入力してください")
        String deviceIdentifier
) {
}
