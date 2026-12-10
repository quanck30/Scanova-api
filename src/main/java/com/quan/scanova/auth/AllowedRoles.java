package com.quan.scanova.auth;

import com.quan.scanova.account.AccountRole;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/*
      ファイル名：AllowedRoles
      作成日：2026/12/10
      作成者：ディンビンクアン
 */
// その API を使えるロールの印。AuthInterceptor が検証順序の1（セッション）と同じところで確かめ、外れていれば FORBIDDEN
// FORBIDDEN は共通エラー（api.md 2.4）なので、Idempotency-Key・ボディの検証より先に返す
// 例：B-01 は {@code @AllowedRoles(AccountRole.STUDENT)}
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
public @interface AllowedRoles {

    /**
     * 使ってよいロール。
     *
     * @return ロールの一覧
     */
    AccountRole[] value();
}
