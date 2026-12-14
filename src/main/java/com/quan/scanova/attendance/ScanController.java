package com.quan.scanova.attendance;

import com.quan.scanova.account.AccountRole;
import com.quan.scanova.auth.AllowedRoles;
import com.quan.scanova.auth.AuthContext;
import com.quan.scanova.common.error.ApiException;
import com.quan.scanova.common.error.ErrorCode;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

/*
      ファイル名：ScanController
      作成日：2026/12/10
      作成者：ディンビンクアン
 */
// B-01 POST /api/v1/attendance/scan（api.md 4）。セッションとロール（学生だけ）の確認は AuthInterceptor が行う（検証順序の1）
@RestController
@RequestMapping("/attendance")
public class ScanController {

    private final ScanService scanService;

    /**
     * コントローラーを作る。
     *
     * @param scanService QR 読取のサービス
     */
    public ScanController(ScanService scanService) {
        this.scanService = scanService;
    }

    /**
     * B-01 QR を読み取って出席を登録する。新規登録・既存の結果のどちらも 200（api.md 4.3）。
     * Idempotency-Key（UUID）は必須で、ない・形が違うときは BAD_REQUEST。
     *
     * @param auth           ログイン中の利用者
     * @param idempotencyKey Idempotency-Key ヘッダー
     * @param request        リクエストボディ（{@code @Valid} で qrCode の形を確かめる）
     * @return 200 と出席の結果
     */
    @AllowedRoles(AccountRole.STUDENT)
    @PostMapping("/scan")
    public Object scan(AuthContext auth,
                       @RequestHeader(value = "Idempotency-Key", required = false) String idempotencyKey,
                       @Valid @RequestBody ScanRequest request) {
        if (idempotencyKey == null || !isUuid(idempotencyKey)) {
            throw new ApiException(ErrorCode.BAD_REQUEST, "Idempotency-Key を付けてください");
        }
        return scanService.scan(auth, idempotencyKey, request);
    }

    /**
     * 文字列が UUID の形かを返す。
     *
     * @param value 調べる文字列
     * @return UUID なら true
     */
    private boolean isUuid(String value) {
        try {
            UUID.fromString(value);
            return true;
        } catch (IllegalArgumentException e) {
            return false;
        }
    }
}
