package com.quan.scanova.lesson;

import com.quan.scanova.attendance.AttendanceRepository;
import com.quan.scanova.qr.QrSession;
import com.quan.scanova.qr.QrSessionRepository;
import com.quan.scanova.qr.QrSessionStatus;
import com.quan.scanova.qr.QrTokens;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;

/*
      ファイル名：ReceptionJob
      作成日：2026/12/10
      作成者：ディンビンクアン
 */
// 受付の時刻処理（api.md 5.1・db.md 5.6・9.2）。1秒ごとに次の3つを行う
// 1. 受付開始（授業開始20分前）を過ぎた授業回を OPEN にする
// 2. 受付終了（授業開始21分後）を過ぎた授業回を終える：発行セッションを ENDED にし、授業回を CLOSED にし、未登録の学生を欠席にする（BR-019・BR-077）
// 3. 期限が切れる直前の QR を作り直す（180秒ごと。BR-012）
// どれも条件付きの UPDATE なので、QR 登録・C-01 と同時に動いても既存の結果を上書きしない。サーバーは1台前提
@Component
public class ReceptionJob {

    private static final Logger log = LoggerFactory.getLogger(ReceptionJob.class);

    // QR は作ってから180秒で作り直す（BR-012）
    private static final Duration QR_LIFETIME = Duration.ofSeconds(180);
    // 処理の間隔。期限がこの時間内に切れる QR を先に作り直し、QR がない時間を作らない
    private static final Duration TICK = Duration.ofSeconds(1);

    private final LessonSessionRepository lessonSessionRepository;
    private final QrSessionRepository qrSessionRepository;
    private final AttendanceRepository attendanceRepository;
    private final ReceptionWindow receptionWindow;
    private final TransactionTemplate transactionTemplate;
    private final Clock clock;

    /**
     * 時刻処理を作る。
     *
     * @param lessonSessionRepository 授業回
     * @param qrSessionRepository     QR 発行セッション
     * @param attendanceRepository    出席情報（自動欠席）
     * @param receptionWindow         受付時間
     * @param transactionTemplate     授業回ごとにトランザクションを分けるため
     * @param clock                   今の時刻を取る時計
     */
    public ReceptionJob(LessonSessionRepository lessonSessionRepository,
                        QrSessionRepository qrSessionRepository,
                        AttendanceRepository attendanceRepository,
                        ReceptionWindow receptionWindow,
                        TransactionTemplate transactionTemplate,
                        Clock clock) {
        this.lessonSessionRepository = lessonSessionRepository;
        this.qrSessionRepository = qrSessionRepository;
        this.attendanceRepository = attendanceRepository;
        this.receptionWindow = receptionWindow;
        this.transactionTemplate = transactionTemplate;
        this.clock = clock;
    }

    /**
     * 1秒ごとに、受付開始・受付終了・QR の自動更新を行う。受付終了を先に行い、終わった授業回の QR は作り直さない。
     */
    @Scheduled(fixedDelay = 1000)
    public void run() {
        Instant now = Instant.now(clock);
        openReceptions(now);
        closeReceptions(now);
        renewQrCodes(now);
    }

    /**
     * 受付開始の時刻を過ぎた未実施の授業回を OPEN にする。
     *
     * @param now 今の時刻
     */
    private void openReceptions(Instant now) {
        transactionTemplate.executeWithoutResult(status -> lessonSessionRepository.markOpen(
                receptionWindow.openedStartLimit(now), receptionWindow.closedStartLimit(now), now));
    }

    /**
     * 受付終了の時刻を過ぎた授業回を、1つずつ別のトランザクションで終える。
     * 発行セッションの終了・受付終了・自動欠席と、その操作履歴を一体で保存する（db.md 9.2）。
     *
     * @param now 今の時刻
     */
    private void closeReceptions(Instant now) {
        for (Long lessonSessionId : lessonSessionRepository.findIdsToClose(receptionWindow.closedStartLimit(now))) {
            try {
                transactionTemplate.executeWithoutResult(status -> close(lessonSessionId, now));
            } catch (RuntimeException e) {
                log.error("受付終了の処理に失敗しました lessonSessionId={}", lessonSessionId, e);
            }
        }
    }

    /**
     * 1つの授業回の受付を終える。他で処理済みなら何もしない。
     *
     * @param lessonSessionId 授業回ID
     * @param now             今の時刻
     */
    private void close(Long lessonSessionId, Instant now) {
        if (lessonSessionRepository.markClosed(lessonSessionId, now) == 0) {
            return;
        }
        LessonSession lesson = lessonSessionRepository.findById(lessonSessionId).orElseThrow();
        qrSessionRepository.endActive(lessonSessionId, receptionWindow.closesAt(lesson));
        int absent = attendanceRepository.markAbsentIfUnregistered(lessonSessionId, now);
        log.info("受付終了 lessonSessionId={} 自動欠席={}人", lessonSessionId, absent);
    }

    /**
     * 期限が次の処理までに切れる QR を作り直す。新しい QR の期限は180秒後か受付終了の早い方。
     * 受付終了の時刻で期限が切れる最後の QR は作り直さない（受付終了の処理で消える）。
     *
     * @param now 今の時刻
     */
    private void renewQrCodes(Instant now) {
        for (QrSession session : qrSessionRepository
                .findByStatusAndCurrentExpiresAtLessThanEqual(QrSessionStatus.ACTIVE, now.plus(TICK))) {
            LessonSession lesson = lessonSessionRepository.findById(session.getLessonSessionId()).orElseThrow();
            Instant closesAt = receptionWindow.closesAt(lesson);
            if (!session.getCurrentExpiresAt().isBefore(closesAt) || !now.isBefore(closesAt)) {
                continue;
            }
            Instant byLifetime = now.plus(QR_LIFETIME);
            Instant expiresAt = byLifetime.isBefore(closesAt) ? byLifetime : closesAt;
            transactionTemplate.executeWithoutResult(status -> qrSessionRepository.renew(
                    session.getQrSessionId(), session.getCurrentToken(), QrTokens.newQrCode(), now, expiresAt));
        }
    }
}
