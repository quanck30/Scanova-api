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

    protected Period() {}

    public Short getPeriodNo() {
        return periodNo;
    }

    public LocalTime getEndTime() {
        return endTime;
    }

    public LocalTime getStartTime() {
        return startTime;
    }
}
