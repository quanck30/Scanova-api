package com.quan.scanova.device;

import com.quan.scanova.common.ReviewStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

/*
      ファイル名：DeviceChangeRequest
      作成日：2026/12/03
      作成者：ディンビンクアン
 */
// 端末変更申請（device_change_requests。db.md 7.2）。今は A-01 で使う列だけを持つ（F-02・G-06・G-07 を作るときに足す）
@Getter
@Entity
@Table(name = "device_change_requests")
public class DeviceChangeRequest {

    @Id
    @Column(name = "device_change_request_id")
    private Long deviceChangeRequestId;

    @Column(name = "student_id", nullable = false)
    private Long studentId;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.NAMED_ENUM)
    @Column(name = "review_result", nullable = false)
    private ReviewStatus reviewResult;

    /**
     * JPA が使うコンストラクタ。
     */
    protected DeviceChangeRequest() {}
}
