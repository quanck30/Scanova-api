package com.quan.scanova.period;

import java.time.LocalTime;

/*
      ファイル名：PeriodResponse
      作成日：2026/11/26
      作成者：ディンビンクアン
 */
public record PeriodResponse(int periodNo, LocalTime startTime, LocalTime endTime) {
    /**
     * 時限のエンティティから応答を作る。
     *
     * @param period 時限
     * @return 時限の応答
     */
    public static PeriodResponse from(Period period) {
        return new PeriodResponse(
                period.getPeriodNo(),
                period.getStartTime(),
                period.getEndTime()
        );
    }
}

