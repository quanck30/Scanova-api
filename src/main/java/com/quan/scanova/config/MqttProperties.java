package com.quan.scanova.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/*
      ファイル名：MqttProperties
      作成日：2026/12/08
      作成者：ディンビンクアン
 */

/**
 * MQTTブローカーへの接続設定（scanova.mqtt.*）。
 *
 * @param url      ブローカーのURL（例：tcp://localhost:1883）
 * @param clientId このサーバーのクライアントID
 */
@ConfigurationProperties(prefix = "scanova.mqtt")
public record MqttProperties(String url, String clientId) {
}
