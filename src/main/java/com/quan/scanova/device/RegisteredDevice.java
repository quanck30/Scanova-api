package com.quan.scanova.device;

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
      ファイル名：RegisteredDevice
      作成日：2026/12/03
      作成者：ディンビンクアン
 */
// 登録端末（registered_devices。db.md 7.1）。今は A-01 で使う列だけを持つ（端末の登録は A-05 を作るときに足す）
@Getter
@Entity
@Table(name = "registered_devices")
public class RegisteredDevice {

    @Id
    @Column(name = "registered_device_id")
    private Long registeredDeviceId;

    @Column(name = "student_id", nullable = false)
    private Long studentId;

    // ANDROID_ID
    @Column(name = "device_identifier", nullable = false)
    private String deviceIdentifier;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.NAMED_ENUM)
    @Column(name = "usage_status", nullable = false)
    private DeviceUsageStatus usageStatus;

    // 端末変更申請による停止（BR-046）。「端末利用不可」とは別
    @Column(name = "login_blocked", nullable = false)
    private boolean loginBlocked;

    // 端末変更の承認で入る（論理削除。BR-047）
    @Column(name = "deleted_at")
    private Instant deletedAt;

    /**
     * JPA が使うコンストラクタ。
     */
    protected RegisteredDevice() {}
}
