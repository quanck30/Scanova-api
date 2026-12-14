package com.quan.scanova.auth;

import org.springframework.http.ResponseCookie;

/*
      ファイル名：SessionCookies
      作成日：2026/12/07
      作成者：ディンビンクアン
 */
// Web のセッション Cookie（SCANOVA_SESSION）を作る・消す（api.md 9.2）
// 渡す（A-01）ときも消す（A-02・SESSION_INVALID）ときも、同じ名前・同じ Path・同じ属性にする
public final class SessionCookies {

    // Web のセッションを入れる Cookie の名前（api.md 9.2。Spring 標準の JSESSIONID は使わない）
    public static final String NAME = "SCANOVA_SESSION";

    private static final String PATH = "/api";

    /**
     * インスタンスを作らせない（static メソッドだけのクラス）。
     */
    private SessionCookies() {}

    /**
     * セッションIDを入れる Cookie を作る（A-01）。
     * 例：SCANOVA_SESSION=kTn3…; Path=/api; Secure; HttpOnly; SameSite=Lax
     * Max-Age・Expires は付けない（ブラウザを閉じると消える。有効期限はサーバーが auth_sessions で判定する）。
     *
     * @param sessionToken セッションID本体
     * @return Set-Cookie に入れる Cookie
     */
    public static ResponseCookie issue(String sessionToken) {
        return base(sessionToken).build();
    }

    /**
     * Cookie を消すための Cookie を作る（A-02 と、SESSION_INVALID を返すとき）。
     * 例：SCANOVA_SESSION=; Path=/api; Max-Age=0; HttpOnly; Secure; SameSite=Lax
     *
     * @return Set-Cookie に入れる Cookie
     */
    public static ResponseCookie clear() {
        return base("").maxAge(0).build();
    }

    /**
     * 名前・Path・属性をそろえた Cookie の作りかけを返す。
     *
     * @param value Cookie の値
     * @return Cookie の作りかけ
     */
    private static ResponseCookie.ResponseCookieBuilder base(String value) {
        return ResponseCookie.from(NAME, value)
                .path(PATH)
                .httpOnly(true)
                .secure(true)
                .sameSite("Lax");
    }
}
