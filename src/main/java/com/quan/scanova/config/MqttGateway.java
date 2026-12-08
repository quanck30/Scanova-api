package com.quan.scanova.config;

/*
      ファイル名：MqttGateway
      作成日：2026/12/08
      作成者：ディンビンクアン
 */

import jakarta.annotation.PreDestroy;
import org.eclipse.paho.client.mqttv3.*;
import org.eclipse.paho.client.mqttv3.persist.MemoryPersistence;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.stereotype.Component;

@Component
@EnableConfigurationProperties(MqttProperties.class)
public class MqttGateway {
    private static final Logger log = LoggerFactory.getLogger(MqttGateway.class);

    private final MqttClient client;
    private final MqttConnectOptions options;

    /**
     * クライアントを作る。起動時には接続しない（ブローカーが止まっていてもアプリを起動できるようにする）。
     *
     * @param props 接続設定
     * @throws MqttException URL の形式が不正なとき
     */
    public MqttGateway(MqttProperties props) throws MqttException {
        this.client = new MqttClient(props.url(), props.clientId(), new MemoryPersistence());
        this.options = new MqttConnectOptions();
        options.setAutomaticReconnect(true);
        options.setCleanSession(true);
        options.setConnectionTimeout(5);
    }

    /**
     * メッセージを QoS 1 で送る。未接続なら先に接続する。
     *
     * @param topic    送り先のトピック
     * @param payload  本文
     * @param retained ブローカーに最後の1件を保持させるか
     * @throws MqttException 接続または送信に失敗したとき
     */
    public synchronized void publish(String topic, byte[] payload, boolean retained) throws MqttException {
        if(!client.isConnected()){
            client.connect(options);
        }
        MqttMessage message = new MqttMessage(payload);
        message.setQos(1);
        message.setRetained(retained);
        client.publish(topic, message);
    }

    /**
     * アプリ終了時に切断してリソースを解放する。
     */
    @PreDestroy
    public void shutdown(){
        try{
            if(client.isConnected()){
                client.disconnect();
            }
            client.close();
        } catch (MqttException e) {
            log.warn("MQTTクライアントの終了に失敗しました: {}", e.getMessage());
        }
    }
}
