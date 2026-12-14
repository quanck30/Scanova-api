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

import java.time.Instant;

/*
      ファイル名：DeviceChangeRequest
      作成日：2026/12/03
      作成者：ディンビンクアン
 */
// 端末変更申請（device_change_requests。db.md 7.2）。今は A-01・A-05 で使う列だけを持つ（F-02・G-06・G-07 を作るときに足す）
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

    // 新端末の登録（A-05）で入る
    @Column(name = "new_device_id")
    private Long newDeviceId;

    // 新端末の登録完了日時。承認（APPROVED）と手続の完了を分ける（BR-048）
    @Column(name = "new_device_registered_at")
    private Instant newDeviceRegisteredAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    /**
     * JPA が使うコンストラクタ。
     */
    protected DeviceChangeRequest() {}

    /**
     * 新端末の登録（A-05）で手続を完了にする（G-06 の progress が COMPLETED になる。api.md 9.7）。
     *
     * @param newDeviceId 登録した新しい端末
     * @param now         登録した時刻
     */
    public void completeWithNewDevice(Long newDeviceId, Instant now) {
        this.newDeviceId = newDeviceId;
        this.newDeviceRegisteredAt = now;
        this.updatedAt = now;
    }
}
