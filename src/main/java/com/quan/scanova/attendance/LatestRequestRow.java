package com.quan.scanova.attendance;

/*
      ファイル名：LatestRequestRow
      作成日：2026/12/10
      作成者：ディンビンクアン
 */
// B-02 で読む、授業回ごとのいちばん新しい出席修正申請（AttendanceRepository#findLatestRequests の結果）
public interface LatestRequestRow {

    /**
     * 授業回IDを返す。
     *
     * @return 授業回ID
     */
    Long getLessonSessionId();

    /**
     * 申請IDを返す。
     *
     * @return 出席修正申請ID
     */
    Long getAttendanceRequestId();

    /**
     * 申請種別を返す。
     *
     * @return EXCUSED_ABSENCE／TRANSPORT_DELAY
     */
    String getRequestType();

    /**
     * 申請状況を返す。
     *
     * @return PENDING／APPROVED／REJECTED
     */
    String getStatus();
}
