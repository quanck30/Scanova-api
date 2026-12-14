package com.quan.scanova.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

/*
      ファイル名：SchedulingConfig
      作成日：2026/12/10
      作成者：ディンビンクアン
 */
// サーバーの時刻処理（{@code @Scheduled}）を動かす。受付開始・受付終了・自動欠席・QR の自動更新（ReceptionJob）
@Configuration
@EnableScheduling
public class SchedulingConfig {
}
