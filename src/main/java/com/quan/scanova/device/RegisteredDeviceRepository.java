package com.quan.scanova.device;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

/*
      ファイル名：RegisteredDeviceRepository
      作成日：2026/12/03
      作成者：ディンビンクアン
 */
public interface RegisteredDeviceRepository extends JpaRepository<RegisteredDevice, Long> {

    /**
     * 学生の有効な登録端末（論理削除されていないもの）を探す。
     * 有効な端末は学生ごとに最大1台（部分UNIQUE。BR-043）。
     *
     * @param studentId 学生ID
     * @return 有効な登録端末。ない（初回、または端末変更の承認後）ときは空
     */
    Optional<RegisteredDevice> findByStudentIdAndDeletedAtIsNull(Long studentId);

    /**
     * その端末識別情報が、有効な登録端末（論理削除されていないもの）として使われているかを返す（A-05）。
     * 学生と有効な端末は1対1（部分UNIQUE。db.md 7.1・Q-12）。
     *
     * @param deviceIdentifier 端末識別情報（ANDROID_ID）
     * @return 使われていれば true
     */
    boolean existsByDeviceIdentifierAndDeletedAtIsNull(String deviceIdentifier);
}
