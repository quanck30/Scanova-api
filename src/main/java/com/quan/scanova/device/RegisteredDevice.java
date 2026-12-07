package com.quan.scanova.device;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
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
// 登録端末（registered_devices。db.md 7.1）。A-01 で確かめ、A-05 で作る
@Getter
@Entity
@Table(name = "registered_devices")
public class RegisteredDevice {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "registered_device_id")
    private Long registeredDeviceId;

    @Column(name = "student_id", nullable = false)
    private Long studentId;

    // ANDROID_ID
    @Column(name = "device_identifier", nullable = false)
    private String deviceIdentifier;

    @Column(name = "registered_at", nullable = false)
    private Instant registeredAt;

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

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    /**
     * JPA が使うコンストラクタ。
     */
    protected RegisteredDevice() {}

    /**
     * 端末登録（A-05）で新しい登録端末を作る。利用可（AVAILABLE）・ログイン停止なしで作る。
     *
     * @param studentId        学生ID
     * @param deviceIdentifier 端末識別情報（A-01 で送られ、セッションに記録した値）
     * @param now              登録した時刻
     * @return 保存前の登録端末
     */
    public static RegisteredDevice register(Long studentId, String deviceIdentifier, Instant now) {
        RegisteredDevice device = new RegisteredDevice();
        device.studentId = studentId;
        device.deviceIdentifier = deviceIdentifier;
        device.registeredAt = now;
        device.usageStatus = DeviceUsageStatus.AVAILABLE;
        device.loginBlocked = false;
        device.createdAt = now;
        device.updatedAt = now;
        return device;
    }
}
