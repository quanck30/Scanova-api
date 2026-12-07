package com.quan.scanova.auth;

import jakarta.validation.constraints.NotNull;

/*
      ファイル名：ChangePasswordRequest
      作成日：2026/12/07
      作成者：ディンビンクアン
 */
// A-04 パスワード変更のリクエストボディ（api.md 9.6）
// currentPassword が必須かはセッションの状態（nextAction）で変わるので、ここではなく AuthService で確かめる
// newPassword の条件（8〜64文字など）も AuthService で確かめ、外れたら PASSWORD_POLICY_VIOLATION にする（BAD_REQUEST ではない）
public record ChangePasswordRequest(

        // 今のパスワード。通常の変更では必須。仮パスワードのまま（CHANGE_PASSWORD）のときは送らない（送られても使わない）
        String currentPassword,

        // 新しいパスワード
        @NotNull(message = "必須です")
        String newPassword
) {
}
