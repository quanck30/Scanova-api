package com.quan.scanova.device;

import com.quan.scanova.common.ReviewStatus;
import org.springframework.data.jpa.repository.JpaRepository;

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
}
