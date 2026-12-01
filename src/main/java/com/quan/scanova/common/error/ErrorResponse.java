package com.quan.scanova.common.error;

import com.fasterxml.jackson.annotation.JsonInclude;

/*
      ファイル名：ErrorResponse
      作成日：2026/11/27
      作成者：ディンビンクアン
 */
public record ErrorResponse(Body error) {
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record Body(String code, String message, Object details) {}

    public record FieldError(String field, String reason) {}

    /**
     * api.md 2.3 の形 {@code { "error": { code, message, details } }} の応答を作る。
     *
     * @param errorCode エラーコード（name() が code になる）
     * @param message   画面に出すメッセージ
     * @param details   項目ごとの理由など。null なら応答に出さない
     * @return エラー応答の本体
     */
    public static ErrorResponse of(ErrorCode errorCode, String message, Object details) {
        return new ErrorResponse(new Body(errorCode.name(), message, details));
    }
}
