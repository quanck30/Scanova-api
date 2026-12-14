package com.quan.scanova.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;

/*
      ファイル名：ClockConfig
      作成日：2026/12/07
      作成者：ディンビンクアン
 */
// 現在時刻を取る Clock。サービスは Instant.now(clock) で今の時刻を取る（テストで時刻を固定できるように）
@Configuration
public class ClockConfig {

    /**
     * システムの時計（UTC）を返す。DB には UTC で保存するので UTC にする。
     *
     * @return UTC のシステムの時計
     */
    @Bean
    public Clock clock() {
        return Clock.systemUTC();
    }
}
