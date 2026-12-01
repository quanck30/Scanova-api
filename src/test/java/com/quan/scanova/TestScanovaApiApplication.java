package com.quan.scanova;

import org.springframework.boot.SpringApplication;

public class TestScanovaApiApplication {

    /**
     * Testcontainers の PostgreSQL を使ってアプリを起動する（{@code spring-boot:test-run}）。
     *
     * @param args 起動時の引数
     */
    public static void main(String[] args) {
        SpringApplication.from(ScanovaApiApplication::main).with(TestcontainersConfiguration.class).run(args);
    }

}
