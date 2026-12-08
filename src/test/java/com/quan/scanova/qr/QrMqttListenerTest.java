package com.quan.scanova.qr;

/*
      ファイル名：QrMqttListenerTest
      作成日：2026/12/08
      作成者：ディンビンクアン
 */

import com.quan.scanova.TestcontainersConfiguration;
import org.eclipse.paho.client.mqttv3.MqttClient;
import org.eclipse.paho.client.mqttv3.MqttMessage;
import org.eclipse.paho.client.mqttv3.persist.MemoryPersistence;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.concurrent.*;


import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@Import(TestcontainersConfiguration.class)
@Testcontainers
class QrMqttListenerTest {
    private static final String TOPIC = "scanova/lesson-sessions/1/qr";

    @Container
    static GenericContainer<?> mosquitto = new GenericContainer<>("eclipse-mosquitto:2")
            .withCommand("mosquitto", "-c", "/mosquitto-no-auth.conf")
            .withExposedPorts(1883);

    /**
     * テスト用ブローカーのURLを設定に入れる。
     *
     * @param registry 設定の登録先
     */
    @DynamicPropertySource
    static void mqtt(DynamicPropertyRegistry registry) {
        registry.add("scanova.mqtt.url", QrMqttListenerTest::brokerUrl);
    }

    @Autowired
    ApplicationEventPublisher publisher;

    /**
     * QRの更新が授業回のトピックに retained で届くことを確かめる。
     *
     * @throws Exception 接続・受信の失敗
     */
    @Test
    void QRの更新を授業回のトピックにretainedで配信する() throws Exception {
        publisher.publishEvent(new QrUpdatedEvent(
                1L,
                301L,
                "ACTIVE",
                "scanova:v1:q7ZpX2kTn3vB9sWm4LrE0a",
                Instant.parse("2026-10-26T23:48:00Z"),
                Instant.parse("2026-10-26T23:51:00Z"),
                Instant.parse("2026-10-27T00:21:00Z")
        ));

        // 送った後に購読しても retained で受け取れる
        BlockingQueue<MqttMessage> received = new LinkedBlockingQueue<>();
        MqttClient sub = new MqttClient(brokerUrl(), "test-sub", new MemoryPersistence());
        sub.connect();
        sub.subscribe(TOPIC,1, ((topic, message) -> received.add(message)));

        MqttMessage message = received.poll(5, TimeUnit.SECONDS);
        sub.disconnect();
        sub.close();

        assertThat(message).isNotNull();
        assertThat(message.isRetained()).isTrue();
        String json = new String(message.getPayload(), StandardCharsets.UTF_8);
        assertThat(json)
                .contains("\"qrCode\":\"scanova:v1:q7ZpX2kTn3vB9sWm4LrE0a\"")
                .contains("\"status\":\"ACTIVE\"")
                .contains("\"expiresAt\":\"2026-10-27T08:51:00+09:00\"");
    }


    /**
     * テスト用ブローカーのURLを返す。
     *
     * @return ブローカーのURL（例：tcp://localhost:32768）
     */
    private static String brokerUrl() {
        return "tcp://" + mosquitto.getHost() + ":" + mosquitto.getMappedPort(1883);
    }
}
