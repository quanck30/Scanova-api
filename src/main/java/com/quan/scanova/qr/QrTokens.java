package com.quan.scanova.qr;

import java.security.SecureRandom;
import java.util.Base64;

/*
      ファイル名：QrTokens
      作成日：2026/12/10
      作成者：ディンビンクアン
 */
// QR の内容を作る（api.md 5.1）。形は scanova:v1:<トークン>。トークンは 128ビットの乱数を base64url にした22文字
// ハッシュにせず、内容そのものを qr_sessions.current_token に保存する（画面に表示し直すため。db.md 6.2）
public final class QrTokens {

    // 読み取ったアプリが Scanova の QR かどうか・形の版を見分ける頭（api.md 4.2.3）
    public static final String PREFIX = "scanova:v1:";

    // 128ビット＝16バイト。base64url（パディングなし）で22文字になる
    private static final int TOKEN_BYTES = 16;

    // 推測できない乱数を作る（SessionTokens と同じく SecureRandom）
    private static final SecureRandom RANDOM = new SecureRandom();

    /**
     * インスタンスを作らせない（static メソッドだけのクラス）。
     */
    private QrTokens() {}

    /**
     * 新しい QR の内容を作る。
     * 例：scanova:v1:q7ZpX2kTn3vB9sWm4LrE0a
     *
     * @return QR に入れる文字列（33文字）
     */
    public static String newQrCode() {
        byte[] bytes = new byte[TOKEN_BYTES];
        RANDOM.nextBytes(bytes);
        return PREFIX + Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }
}
