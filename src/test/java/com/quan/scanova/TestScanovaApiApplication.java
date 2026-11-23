package com.quan.scanova;

import org.springframework.boot.SpringApplication;

public class TestScanovaApiApplication {

    public static void main(String[] args) {
        SpringApplication.from(ScanovaApiApplication::main).with(TestcontainersConfiguration.class).run(args);
    }

}
