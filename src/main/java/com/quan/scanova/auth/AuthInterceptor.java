package com.quan.scanova.auth;

import com.quan.scanova.common.error.ApiException;
import com.quan.scanova.common.error.ErrorCode;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.HandlerInterceptor;

import java.util.Arrays;

/*
      ファイル名：AuthInterceptor
      作成日：2026/12/07
      作成者：ディンビンクアン
 */
// API を実行する前に、ログインセッションと nextAction を確かめる（api.md 2.2・9.2）
// どの API でも検証順序の1番目「ログインセッション・CSRF トークン」にあたる。{@code @AllowedRoles} があればロールもここで確かめる。担当範囲の検証は各 API で行う
// 対象のパスは WebConfig で決める（A-01・A-02 は対象外）
@Component
public class AuthInterceptor implements HandlerInterceptor {

    // 確かめた利用者（AuthContext）を入れるリクエスト属性の名前。AuthContextArgumentResolver が読む
    public static final String AUTH_CONTEXT_ATTRIBUTE = AuthInterceptor.class.getName() + ".AUTH_CONTEXT";

    private final SessionAuthenticator sessionAuthenticator;

    /**
     * インターセプターを作る。
     *
     * @param sessionAuthenticator セッションの検証
     */
    public AuthInterceptor(SessionAuthenticator sessionAuthenticator) {
        this.sessionAuthenticator = sessionAuthenticator;
    }

    /**
     * セッション・CSRF を確かめ（SESSION_INVALID／CSRF_INVALID）、nextAction でその API を呼べるかを確かめ、{@code @AllowedRoles} のロールかを確かめて（FORBIDDEN）、
     * ログイン中の利用者をリクエスト属性に入れる。
     * nextAction が NONE でないときは、ハンドラーの {@code @AllowedNextActions} に含まれていなければ
     * CHANGE_PASSWORD は PASSWORD_CHANGE_REQUIRED、REGISTER_DEVICE は DEVICE_REGISTRATION_REQUIRED にする（api.md 9.2）。
     * Controller のメソッドでないもの（静的リソース・存在しないパスなど）は確かめずに通す。
     *
     * @param request  HTTP リクエスト
     * @param response HTTP レスポンス
     * @param handler  呼ばれるハンドラー
     * @return いつも true（呼べないときは ApiException を投げる）
     */
    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        if (!(handler instanceof HandlerMethod handlerMethod)) {
            return true;
        }

        AuthContext auth = sessionAuthenticator.authenticate(request);

        if (auth.nextAction() != NextAction.NONE && !isAllowed(handlerMethod, auth.nextAction())) {
            throw new ApiException(auth.nextAction() == NextAction.CHANGE_PASSWORD
                    ? ErrorCode.PASSWORD_CHANGE_REQUIRED
                    : ErrorCode.DEVICE_REGISTRATION_REQUIRED);
        }

        AllowedRoles roles = handlerMethod.getMethodAnnotation(AllowedRoles.class);
        if (roles != null) {
            auth.requireRole(roles.value());
        }

        request.setAttribute(AUTH_CONTEXT_ATTRIBUTE, auth);
        return true;
    }

    /**
     * ハンドラーの {@code @AllowedNextActions} に、その nextAction が含まれているかを返す。
     *
     * @param handlerMethod 呼ばれる Controller のメソッド
     * @param nextAction    今のセッションの nextAction（NONE 以外）
     * @return 含まれていれば true。注釈がなければ false
     */
    private boolean isAllowed(HandlerMethod handlerMethod, NextAction nextAction) {
        AllowedNextActions allowed = handlerMethod.getMethodAnnotation(AllowedNextActions.class);
        return allowed != null && Arrays.asList(allowed.value()).contains(nextAction);
    }
}
