package com.quan.scanova.device;

import com.quan.scanova.common.ReviewStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

/*
      ファイル名：DeviceChangeRequestRepository
      作成日：2026/12/03
      作成者：ディンビンクアン
 */
public interface DeviceChangeRequestRepository extends JpaRepository<DeviceChangeRequest, Long> {

    /**
     * 学生に、指定した審査結果の端末変更申請があるかを返す。
     * A-01 では PENDING（審査中）を渡し、DEVICE_CHANGE_PENDING を返すかを決める。
     *
     * @param studentId    学生ID
     * @param reviewResult 審査結果
     * @return あれば true
     */
    boolean existsByStudentIdAndReviewResult(Long studentId, ReviewStatus reviewResult);

    /**
     * 学生の、指定した審査結果で新端末の登録がまだの端末変更申請を探す。
     * A-05 では APPROVED（承認済み）を渡し、新端末の登録待ちの申請を完了にする。
     * 未完了の申請は学生ごとに最大1件（部分UNIQUE。db.md 7.2）。
     *
     * @param studentId    学生ID
     * @param reviewResult 審査結果
     * @return 見つかった申請。ないときは空
     */
    Optional<DeviceChangeRequest> findByStudentIdAndReviewResultAndNewDeviceRegisteredAtIsNull(
            Long studentId, ReviewStatus reviewResult);
}
