package com.quan.scanova.auth;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/*
      ファイル名：AllowedNextActions
      作成日：2026/12/03
      作成者：ディンビンクアン
 */
// nextAction が NONE でないセッション（仮パスワードのまま・端末未登録）でも呼べる API に付ける印（api.md 9.2）
// 付いていない API は NONE のときだけ呼べる。AuthInterceptor が実行前にこの印を見る
// 例：A-03 は {@code @AllowedNextActions({NextAction.CHANGE_PASSWORD, NextAction.REGISTER_DEVICE})}
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
public @interface AllowedNextActions {

    /**
     * NONE のほかに呼んでよい nextAction。
     *
     * @return 呼んでよい nextAction の一覧
     */
    NextAction[] value();
}
