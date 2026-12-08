package com.quan.scanova.qr;

/*
      ファイル名：QrMqttListener
      作成日：2026/12/08
      作成者：ディンビンクアン
 */

import com.quan.scanova.config.MqttGateway;
import org.eclipse.paho.client.mqttv3.MqttException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionalEventListener;
import tools.jackson.databind.json.JsonMapper;

import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;

@Component
public class QrMqttListener {
    private static final Logger log = LoggerFactory.getLogger(QrMqttListener.class);
    private static final ZoneId JST = ZoneId.of("Asia/Tokyo");

    private final MqttGateway mqtt;
    private final JsonMapper jsonMapper;

    /**
     * リスナーを作る。
     *
     * @param mqtt       MQTTの送信口
     * @param jsonMapper JSONへの変換
     */
    public QrMqttListener(MqttGateway mqtt, JsonMapper jsonMapper) {
        this.mqtt = mqtt;
        this.jsonMapper = jsonMapper;
    }

    /**
     * QRの更新を授業回のトピックへ retained で送る。コミット後に動く。
     * 送れなくてもQRの発行は失敗させない（ログだけ残す）。
     *
     * @param event QRの更新イベント
     */
    @TransactionalEventListener(fallbackExecution = true)
    public void onQrUpdated(QrUpdatedEvent event) {
        String topic = "scanova/lesson-sessions/" + event.lessonSessionId() + "/qr";
        QrMqttPayload payload = new QrMqttPayload(
                event.qrSessionId(),
                event.status(),
                event.qrCode(),
                toJst(event.issuedAt()),
                toJst(event.expiresAt()),
                toJst(event.receptionClosesAt()),
                toJst(Instant.now()));

        try {
            mqtt.publish(topic, jsonMapper.writeValueAsBytes(payload),true);
        }catch (MqttException e){
            log.warn("QRをMQTTで配信できませんでした（{}）: {}", topic, e.getMessage());
        }
    }

    /**
     * 日時を +09:00 付き ISO 8601（秒まで）にする。
     *
     * @param instant 日時（null 可）
     * @return 文字列。引数が null なら null
     */
    private static String toJst(Instant instant) {
        if(instant == null) {
            return null;
        }
        return instant.atZone(JST).toOffsetDateTime()
                .truncatedTo(ChronoUnit.SECONDS)
                .format(DateTimeFormatter.ISO_OFFSET_DATE_TIME);
    }

    record QrMqttPayload(
            long qrSessionId,
            String status,
            String qrCode,
            String issuedAt,
            String expiresAt,
            String receptionClosesAt,
            String serverTime) {
    }

}
