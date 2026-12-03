package com.quan.scanova.common;

/*
      ファイル名：Profile
      作成日：2026/12/03
      作成者：ディンビンクアン
 */
// アカウントに紐付くプロフィール（students・teachers・admins）の共通の形
// システム管理者はプロフィールを持たない（db.md 4.4）
public interface Profile {

    /**
     * アカウントIDを返す。
     *
     * @return アカウントID
     */
    Long getAccountId();

    /**
     * 姓を返す。
     *
     * @return 姓
     */
    String getLastName();

    /**
     * 名を返す。
     *
     * @return 名
     */
    String getFirstName();

    /**
     * 在籍・在職の状態から見て、ログインできるかを返す（api.md 9.3 の ACCOUNT_DISABLED の判定）。
     * accounts.status は別に確かめる。
     *
     * @return ログインできる状態なら true
     */
    boolean isLoginAllowed();
}
