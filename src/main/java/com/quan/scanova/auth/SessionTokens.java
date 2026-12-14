package com.quan.scanova.auth;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.HexFormat;

/*
      ファイル名：SessionTokens
      作成日：2026/12/03
      作成者：ディンビンクアン
 */
// セッションID・CSRF トークンを作り、DB に保存するハッシュに変える（api.md 9.2）
// 本体はクライアントだけが持ち、DB には SHA-256 だけを保存する（DB が漏れてもなりすませないため）
public final class SessionTokens {

    // 256ビット＝32バイト。base64url（パディングなし）で43文字になる
    private static final int TOKEN_BYTES = 32;

    // 推測できない乱数を作る（Random ではなく SecureRandom を使う）。スレッドをまたいで使ってよい
    private static final SecureRandom RANDOM = new SecureRandom();

    /**
     * インスタンスを作らせない（static メソッドだけのクラス）。
     */
    private SessionTokens() {}

    /**
     * 新しいトークン（セッションID・CSRF トークン）を作る。
     *
     * @return 256ビットの乱数を base64url（パディングなし）にした43文字の文字列
     */
    public static String newToken() {
        byte[] bytes = new byte[TOKEN_BYTES];
        RANDOM.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    /**
     * セッションIDから、そのセッションの CSRF トークンを作る（Web だけ）。
     * 同じセッションIDからはいつも同じ値になるので、A-03 で Cookie のセッションIDから作り直して返せる
     * （DB には CSRF トークンのハッシュしか持たないため。タブを複数開いても同じトークンを使える）。
     * Cookie は JavaScript から読めない（HttpOnly）ので、他のサイトがこの値を作ることはできない。
     *
     * @param sessionToken セッションID本体
     * @return CSRF トークン（16進数64文字）
     */
    public static String csrfTokenFor(String sessionToken) {
        return hash(sessionToken + ":csrf");
    }

    /**
     * トークンを SHA-256 のハッシュ（16進数64文字）に変える。auth_sessions に保存する値と、届いたトークンを照らし合わせる値。
     *
     * @param token トークン本体
     * @return SHA-256 の16進数（小文字64文字）
     */
    public static String hash(String token) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hashed = digest.digest(token.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(hashed);
        } catch (NoSuchAlgorithmException e) {
            // SHA-256 はどの Java にも必ずあるので、ここには来ない
            // ApiException にしないのは、利用者の操作で起きる業務エラーではなく、環境の故障だから。
            // ふつうの例外にすると GlobalExceptionHandler の handleUnexpected がスタックトレースをログに出し、
            // 応答は SERVER_ERROR（api.md 2.3 の形）になる。ApiException だとログに残らず原因を調べられない
            throw new IllegalStateException("SHA-256 を使えません", e);
        }
    }
}
