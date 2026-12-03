package com.quan.scanova.auth;

/*
      ファイル名：SessionRevokedReason
      作成日：2026/12/03
      作成者：ディンビンクアン
 */

// セッションの失効理由（PostgreSQL の ENUM session_revoked_reason。db.md 4.2・9.5）
// 内部だけで使う値なので、画面に出すラベル（code_labels）はない
public enum SessionRevokedReason {
    // ログアウトした（A-02）
    LOGOUT,
    // パスワードを変えた（A-04。BR-065）
    PASSWORD_CHANGED,
    // 先生が端末変更申請を登録した（F-02。BR-046）
    DEVICE_CHANGE,
    // 学生が別にログインした（A-01。学生のセッションは1つだけ）
    LOGIN_ELSEWHERE,
    // 仮パスワードを再発行した（H-32・J-04）
    PASSWORD_REISSUED,
    // 退学・卒業・利用停止にした（H-04・H-08・J-03）
    ACCOUNT_DISABLED
}
