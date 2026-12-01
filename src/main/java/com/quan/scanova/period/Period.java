package com.quan.scanova.period;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.LocalTime;

/*
      ファイル名：Period
      作成日：2026/11/26
      作成者：ディンビンクアン
 */
@Entity
@Table(name = "periods")
public class Period {

    @Id
    @Column(name = "period_no")
    private Short periodNo;

    @Column(name = "start_time", nullable = false)
    private LocalTime startTime;

    @Column(name = "end_time", nullable = false)
    private LocalTime endTime;

    /**
     * JPA が使うコンストラクタ（アプリからは作らない。時限は初期データだけ）。
     */
    protected Period() {}

    /**
     * 時限番号を返す。
     *
     * @return 時限番号（1〜5）
     */
    public Short getPeriodNo() {
        return periodNo;
    }

    /**
     * 終了時刻を返す。
     *
     * @return 時限の終了時刻
     */
    public LocalTime getEndTime() {
        return endTime;
    }

    /**
     * 開始時刻を返す。
     *
     * @return 時限の開始時刻
     */
    public LocalTime getStartTime() {
        return startTime;
    }
}
