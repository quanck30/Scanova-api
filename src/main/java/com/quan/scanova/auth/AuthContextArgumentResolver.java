package com.quan.scanova.auth;

import com.quan.scanova.common.error.ApiException;
import com.quan.scanova.common.error.ErrorCode;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.core.MethodParameter;
import org.springframework.stereotype.Component;
import org.springframework.web.bind.support.WebDataBinderFactory;
import org.springframework.web.context.request.NativeWebRequest;
import org.springframework.web.method.support.HandlerMethodArgumentResolver;
import org.springframework.web.method.support.ModelAndViewContainer;

/*
      ファイル名：AuthContextArgumentResolver
      作成日：2026/12/07
      作成者：ディンビンクアン
 */
// Controller のメソッドの引数 AuthContext に、AuthInterceptor が確かめた利用者を渡す
// 例：public LoginResponse session(AuthContext auth) { … }
@Component
public class AuthContextArgumentResolver implements HandlerMethodArgumentResolver {

    /**
     * 引数の型が AuthContext のときだけ受け持つ。
     *
     * @param parameter Controller のメソッドの引数
     * @return AuthContext なら true
     */
    @Override
    public boolean supportsParameter(MethodParameter parameter) {
        return AuthContext.class.equals(parameter.getParameterType());
    }

    /**
     * リクエスト属性から AuthContext を取り出して渡す。
     * ないのは AuthInterceptor の対象外のパスで AuthContext を受け取ろうとしたときなので、SESSION_INVALID にする
     * （ログインを確かめずに先へ進ませないため）。
     *
     * @param parameter     Controller のメソッドの引数
     * @param mavContainer  使わない
     * @param webRequest    リクエスト
     * @param binderFactory 使わない
     * @return ログイン中の利用者
     */
    @Override
    public Object resolveArgument(MethodParameter parameter, ModelAndViewContainer mavContainer,
                                  NativeWebRequest webRequest, WebDataBinderFactory binderFactory) {
        HttpServletRequest request = webRequest.getNativeRequest(HttpServletRequest.class);
        Object auth = request == null ? null : request.getAttribute(AuthInterceptor.AUTH_CONTEXT_ATTRIBUTE);
        if (auth instanceof AuthContext context) {
            return context;
        }
        throw new ApiException(ErrorCode.SESSION_INVALID);
    }
}
