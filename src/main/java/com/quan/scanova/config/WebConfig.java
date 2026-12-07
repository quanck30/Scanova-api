package com.quan.scanova.config;

import com.quan.scanova.auth.AuthContextArgumentResolver;
import com.quan.scanova.auth.AuthInterceptor;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.method.HandlerTypePredicate;
import org.springframework.web.method.support.HandlerMethodArgumentResolver;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.PathMatchConfigurer;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.util.List;

/*
      ファイル名：WebConfig
      作成日：2026/11/26
      作成者：ディンビンクアン
 */
// APIのベースURLと、ログインの確認（AuthInterceptor）
@Configuration
public class WebConfig implements WebMvcConfigurer {

    private final AuthInterceptor authInterceptor;
    private final AuthContextArgumentResolver authContextArgumentResolver;

    /**
     * 設定を作る。
     *
     * @param authInterceptor             ログインセッションと nextAction の確認
     * @param authContextArgumentResolver Controller の引数 AuthContext を渡すもの
     */
    public WebConfig(AuthInterceptor authInterceptor, AuthContextArgumentResolver authContextArgumentResolver) {
        this.authInterceptor = authInterceptor;
        this.authContextArgumentResolver = authContextArgumentResolver;
    }

    /**
     * すべての {@code @RestController} のパスの先頭に /api/v1 を付ける（api.md 2.1）。
     *
     * @param configurer パスの設定
     */
    @Override
    public void configurePathMatch(PathMatchConfigurer configurer) {
        configurer.addPathPrefix("/api/v1", HandlerTypePredicate.forAnnotation(RestController.class));
    }

    /**
     * /api/v1 のすべての API で、実行前にログインセッションを確かめる（api.md 2.2・9.2）。
     * 対象外は A-01 ログイン（ログイン前に呼ぶ）と A-02 ログアウト（失効済みのセッションでも 204 を返すため。api.md 9.4）。
     *
     * @param registry インターセプターの登録先
     */
    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(authInterceptor)
                .addPathPatterns("/api/v1/**")
                .excludePathPatterns("/api/v1/auth/login", "/api/v1/auth/logout");
    }

    /**
     * Controller の引数 AuthContext を受け取れるようにする。
     *
     * @param resolvers 引数リゾルバーの登録先
     */
    @Override
    public void addArgumentResolvers(List<HandlerMethodArgumentResolver> resolvers) {
        resolvers.add(authContextArgumentResolver);
    }
}
