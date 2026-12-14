package com.quan.scanova.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import tools.jackson.core.JsonGenerator;
import tools.jackson.databind.JacksonModule;
import tools.jackson.databind.SerializationContext;
import tools.jackson.databind.module.SimpleModule;
import tools.jackson.databind.ser.std.StdSerializer;

import java.time.Instant;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;

/*
      ファイル名：JacksonConfig
      作成日：2026/12/03
      作成者：ディンビンクアン
 */
// JSON の出し方の設定（Spring Boot 4 は Jackson 3。パッケージは tools.jackson）
// 応答の DTO では日時を Instant（UTC）のまま持ち、JSON にするときだけ +09:00 付きにする（api.md 2.1）
@Configuration
public class JacksonConfig {

    // 日本時間（夏時間がないので固定の +09:00 でよい）
    private static final ZoneOffset JST = ZoneOffset.ofHours(9);

    // 例：2026-10-27T09:00:00+09:00。秒より細かい部分は書かない（.123456 などを出さない）
    private static final DateTimeFormatter API_DATE_TIME =
            DateTimeFormatter.ofPattern("uuuu-MM-dd'T'HH:mm:ssXXX").withZone(JST);

    /**
     * Instant を api.md 2.1 の形で書き出すモジュールを登録する。
     * JacksonModule の Bean は Spring Boot が自動で JSON の変換に組み込む。
     *
     * @return Instant の書き出し方を入れたモジュール
     */
    @Bean
    public JacksonModule apiDateTimeModule() {
        SimpleModule module = new SimpleModule("api-date-time");
        module.addSerializer(Instant.class, new InstantAsJstSerializer());
        return module;
    }

    // Instant を +09:00 付きの文字列にする。null の項目は Jackson がこれを呼ばずに null と書く
    static class InstantAsJstSerializer extends StdSerializer<Instant> {

        /**
         * どの型を扱うかを親に伝えて作る。
         */
        InstantAsJstSerializer() {
            super(Instant.class);
        }

        /**
         * 1つの Instant を書き出す。
         * 例：2026-10-27T00:00:00.123456Z → "2026-10-27T09:00:00+09:00"
         *
         * @param value     書き出す日時（UTC）
         * @param generator JSON を書く先
         * @param context   変換の設定（ここでは使わない）
         */
        @Override
        public void serialize(Instant value, JsonGenerator generator, SerializationContext context) {
            generator.writeString(API_DATE_TIME.format(value));
        }
    }
}
