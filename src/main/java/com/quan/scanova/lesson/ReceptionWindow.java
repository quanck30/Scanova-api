package com.quan.scanova.lesson;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.Instant;

/*
      ファイル名：ReceptionWindow
      作成日：2026/12/10
      作成者：ディンビンクアン
 */
// 出席の受付時間（授業開始20分前〜21分後）と受付状態を、授業回の start_at から求める（api.md 2.9・db.md 5.6）
// 受付の時刻・受付状態の判定はすべてここを通す（B-01・B-03・C-01・C-02・受付の時刻処理）。画面に返す受付状態も DB の列ではなくここで求める
// 「20分前」「21分後」は application.yaml の scanova.reception.open-before・close-after の1か所だけに置く（06 NFR-022）
@Component
public class ReceptionWindow {

    private final Duration openBefore;
    private final Duration closeAfter;

    /**
     * 設定から受付時間を作る。
     *
     * @param openBefore 授業開始の何分前から受付を始めるか（BR-011・BR-020。例：20m）
     * @param closeAfter 授業開始の何分後に受付を終えるか（BR-019。例：21m）
     */
    public ReceptionWindow(@Value("${scanova.reception.open-before}") Duration openBefore,
                           @Value("${scanova.reception.close-after}") Duration closeAfter) {
        this.openBefore = openBefore;
        this.closeAfter = closeAfter;
    }

    /**
     * 受付が始まる時刻を返す。
     *
     * @param lesson 授業回
     * @return 授業開始20分前
     */
    public Instant opensAt(LessonSession lesson) {
        return opensAt(lesson.getStartAt());
    }

    /**
     * 受付が終わる時刻を返す。この時刻ちょうどからは受付終了。
     *
     * @param lesson 授業回
     * @return 授業開始21分後
     */
    public Instant closesAt(LessonSession lesson) {
        return closesAt(lesson.getStartAt());
    }

    /**
     * 授業開始時刻から、受付が始まる時刻を返す。
     *
     * @param startAt 授業開始日時
     * @return 授業開始20分前
     */
    public Instant opensAt(Instant startAt) {
        return startAt.minus(openBefore);
    }

    /**
     * 授業開始時刻から、受付が終わる時刻を返す。
     *
     * @param startAt 授業開始日時
     * @return 授業開始21分後
     */
    public Instant closesAt(Instant startAt) {
        return startAt.plus(closeAfter);
    }

    /**
     * 指定した時刻に受付開始を過ぎている授業回の、授業開始日時の上限を返す（受付の時刻処理で授業回を探すため）。
     *
     * @param now 今の時刻
     * @return 授業開始がこの時刻以前なら受付開始を過ぎている（今 + 20分）
     */
    public Instant openedStartLimit(Instant now) {
        return now.plus(openBefore);
    }

    /**
     * 指定した時刻に受付終了を過ぎている授業回の、授業開始日時の上限を返す（受付の時刻処理で授業回を探すため）。
     *
     * @param now 今の時刻
     * @return 授業開始がこの時刻以前なら受付終了（今 − 21分）
     */
    public Instant closedStartLimit(Instant now) {
        return now.minus(closeAfter);
    }

    /**
     * 指定した時刻が受付開始より前かを返す。
     *
     * @param lesson 授業回
     * @param now    判定する時刻（サーバーの時刻）
     * @return 授業開始20分前より前なら true
     */
    public boolean isBeforeOpen(LessonSession lesson, Instant now) {
        return now.isBefore(opensAt(lesson));
    }

    /**
     * 指定した時刻が受付終了後かを返す。
     *
     * @param lesson 授業回
     * @param now    判定する時刻（サーバーの時刻）
     * @return 授業開始21分後かそれより後なら true
     */
    public boolean isClosed(LessonSession lesson, Instant now) {
        return !now.isBefore(closesAt(lesson));
    }

    /**
     * 指定した時刻の受付状態を返す（開始20分前より前は NOT_STARTED、開始21分後からは CLOSED、その間は OPEN）。
     *
     * @param lesson 授業回
     * @param now    判定する時刻（サーバーの時刻）
     * @return 受付状態
     */
    public ReceptionStatus statusAt(LessonSession lesson, Instant now) {
        if (isBeforeOpen(lesson, now)) {
            return ReceptionStatus.NOT_STARTED;
        }
        return isClosed(lesson, now) ? ReceptionStatus.CLOSED : ReceptionStatus.OPEN;
    }
}
