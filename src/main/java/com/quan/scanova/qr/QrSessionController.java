package com.quan.scanova.qr;

import com.quan.scanova.auth.AuthContext;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/*
      ファイル名：QrSessionController
      作成日：2026/12/10
      作成者：ディンビンクアン
 */
// C QR発行（api.md 5）。C-01 POST・C-02 GET /api/v1/lesson-sessions/{lessonSessionId}/qr-session
// セッション・CSRF の確認は AuthInterceptor が行う（検証順序の1）
@RestController
@RequestMapping("/lesson-sessions/{lessonSessionId}/qr-session")
public class QrSessionController {

    private final QrSessionService qrSessionService;

    /**
     * コントローラーを作る。
     *
     * @param qrSessionService QR 発行のサービス
     */
    public QrSessionController(QrSessionService qrSessionService) {
        this.qrSessionService = qrSessionService;
    }

    /**
     * C-01 発行開始（api.md 5.3）。新しく作れば 201、発行中のセッションがあれば 200 で同じ形を返す。
     * 別の画面と同時に作って部分UNIQUE に当たったときは、もう一度呼ぶ（2回目は発行中のセッションが見つかり 200 になる。api.md 5.7）。
     *
     * @param auth            ログイン中の利用者
     * @param lessonSessionId 授業回ID
     * @param request         リクエストボディ（位置）。ないときは null（LOCATION_UNAVAILABLE にするため必須にしない）
     * @return 201 か 200 と QR 発行セッション
     */
    @PostMapping
    public ResponseEntity<QrSessionResponse> issue(AuthContext auth,
                                                   @PathVariable Long lessonSessionId,
                                                   @RequestBody(required = false) IssueQrRequest request) {
        QrSessionService.IssueResult result;
        try {
            result = qrSessionService.issue(auth, lessonSessionId, request);
        } catch (DataIntegrityViolationException e) {
            result = qrSessionService.issue(auth, lessonSessionId, request);
        }
        HttpStatus status = result.created() ? HttpStatus.CREATED : HttpStatus.OK;
        return ResponseEntity.status(status).body(result.body());
    }

    /**
     * C-02 現在の QR の取得（api.md 5.4）。まだ発行していなければ 404 QR_SESSION_NOT_STARTED。
     *
     * @param auth            ログイン中の利用者
     * @param lessonSessionId 授業回ID
     * @return 200 と QR 発行セッション
     */
    @GetMapping
    public QrSessionResponse current(AuthContext auth, @PathVariable Long lessonSessionId) {
        return qrSessionService.current(auth, lessonSessionId);
    }
}
