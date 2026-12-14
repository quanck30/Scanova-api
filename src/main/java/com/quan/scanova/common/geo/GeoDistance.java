package com.quan.scanova.common.geo;

/*
      ファイル名：GeoDistance
      作成日：2026/12/10
      作成者：ディンビンクアン
 */
// 2点の緯度・経度から距離（m）を求める（ハバーサインの公式。地球を半径 6,371km の球とみなす）
// B-01 で QR 発行位置と学生の位置が 100m 以内かを確かめるのに使う（BR-028）
public final class GeoDistance {

    private static final double EARTH_RADIUS_M = 6_371_000;

    /**
     * インスタンスを作らせない（static メソッドだけのクラス）。
     */
    private GeoDistance() {}

    /**
     * 2点の距離を求める。
     *
     * @param lat1 1点目の緯度（度）
     * @param lon1 1点目の経度（度）
     * @param lat2 2点目の緯度（度）
     * @param lon2 2点目の経度（度）
     * @return 距離（m）
     */
    public static double meters(double lat1, double lon1, double lat2, double lon2) {
        double dLat = Math.toRadians(lat2 - lat1);
        double dLon = Math.toRadians(lon2 - lon1);
        double a = Math.sin(dLat / 2) * Math.sin(dLat / 2)
                + Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2))
                * Math.sin(dLon / 2) * Math.sin(dLon / 2);
        return 2 * EARTH_RADIUS_M * Math.asin(Math.sqrt(a));
    }
}
