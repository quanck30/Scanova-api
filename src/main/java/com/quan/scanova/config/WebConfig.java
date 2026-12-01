package com.quan.scanova.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.method.HandlerTypePredicate;
import org.springframework.web.servlet.config.annotation.PathMatchConfigurer;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/*
      ファイル名：WebConfig
      作成日：2026/11/26
      作成者：ディンビンクアン
 */
// APIのベースURL
@Configuration
public class WebConfig implements WebMvcConfigurer {
    /**
     * すべての {@code @RestController} のパスの先頭に /api/v1 を付ける（api.md 2.1）。
     *
     * @param configurer パスの設定
     */
    @Override
    public void configurePathMatch(PathMatchConfigurer configurer) {
        configurer.addPathPrefix("/api/v1", HandlerTypePredicate.forAnnotation(RestController.class));
    }
}
