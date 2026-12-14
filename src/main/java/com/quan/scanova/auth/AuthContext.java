package com.quan.scanova.auth;

import com.quan.scanova.account.AccountRole;
import com.quan.scanova.common.error.ApiException;
import com.quan.scanova.common.error.ErrorCode;

import java.util.Arrays;

/*
      ファイル名：AuthContext
      作成日：2026/12/03
      作成者：ディンビンクアン
 */
// ログイン中の利用者（このリクエストを送った人）。AuthInterceptor がセッションを確かめて作る
// Controller は引数に AuthContext を書くだけで受け取れる（AuthContextArgumentResolver）
public record AuthContext(
        // セッションIDの SHA-256（auth_sessions の主キー。ログアウトなどで使う）
        String authSessionId,
        Long accountId,
        AccountRole role,
        SessionClient client,
        // 今のセッションの状態（CHANGE_PASSWORD・REGISTER_DEVICE・NONE）
        NextAction nextAction,
        // 学生で端末が登録済みのときだけ。それ以外は null
        Long registeredDeviceId
) {

    /**
     * ロールがどれかに当たるかを確かめ、当たらなければ FORBIDDEN にする。
     * 権限の検証は API ごとの検証順序（api.md）のところで呼ぶ。
     * 例：auth.requireRole(AccountRole.ADMIN)
     *
     * @param allowed 使ってよいロール
     */
    public void requireRole(AccountRole... allowed) {
        if (Arrays.stream(allowed).noneMatch(r -> r == role)) {
            throw new ApiException(ErrorCode.FORBIDDEN);
        }
    }
}
