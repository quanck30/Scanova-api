package com.quan.scanova;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;

@Import(TestcontainersConfiguration.class)
@SpringBootTest
class ScanovaApiApplicationTests {

    /**
     * アプリの起動（Spring のコンテキストの読み込み）に成功する。
     */
    @Test
    void contextLoads() {
    }

}
