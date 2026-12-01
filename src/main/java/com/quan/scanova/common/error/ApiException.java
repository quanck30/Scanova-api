package com.quan.scanova.common.error;

/*
      ファイル名：ApiException
      作成日：2026/11/27
      作成者：ディンビンクアン
 */

// 業務エラー。GlobalExceptionHandler が api.md 2.3 の形の応答に変える
public class ApiException extends RuntimeException{
    private final ErrorCode errorCode;
    private final Object details;

    /**
     * ErrorCode の既定のメッセージで業務エラーを作る。
     *
     * @param errorCode エラーコード
     */
    public ApiException(ErrorCode errorCode) {
        this(errorCode, errorCode.getMessage(), null);
    }

    /**
     * 場面に合わせたメッセージで業務エラーを作る。
     *
     * @param errorCode エラーコード
     * @param message   画面に出すメッセージ
     */
    public ApiException(ErrorCode errorCode, String message) {
        this(errorCode, message, null);
    }

    /**
     * details 付きの業務エラーを作る。
     *
     * @param errorCode エラーコード
     * @param message   画面に出すメッセージ
     * @param details   応答の details に入れる内容（例：DUPLICATE で既存の ID、CONFLICT_STALE で最新の内容）
     */
    public ApiException(ErrorCode errorCode, String message,Object details) {
        super(message);
        this.errorCode = errorCode;
        this.details = details;
    }

    /**
     * エラーコードを返す。
     *
     * @return エラーコード
     */
    public ErrorCode getErrorCode() {
        return errorCode;
    }

    /**
     * 応答の details に入れる内容を返す。
     *
     * @return details の内容。ないときは null
     */
    public Object getDetails() {
        return details;
    }
}
