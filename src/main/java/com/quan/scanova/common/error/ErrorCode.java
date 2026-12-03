package com.quan.scanova.common.error;

/*
      ファイル名：ErrorCode
      作成日：2026/11/27
      作成者：ディンビンクアン
 */

import org.springframework.http.HttpStatus;

// API のエラーコード（api.md 2.4 と各グループのエラー表）。name() がそのまま応答の code になる
public enum ErrorCode {

    // ===== 共通（api.md 2.4） =====
    BAD_REQUEST(HttpStatus.BAD_REQUEST, "入力内容を確認してください"),
    SESSION_INVALID(HttpStatus.UNAUTHORIZED, "ログインしてください"),
    PASSWORD_CHANGE_REQUIRED(HttpStatus.FORBIDDEN, "パスワードを設定してください"),
    DEVICE_REGISTRATION_REQUIRED(HttpStatus.FORBIDDEN, "端末を登録してください"),
    FORBIDDEN(HttpStatus.FORBIDDEN, "権限がありません"),
    CSRF_INVALID(HttpStatus.FORBIDDEN, "画面を再読み込みしてください"),
    NOT_FOUND(HttpStatus.NOT_FOUND,"対象が見つかりません"),
    CONFLICT_STALE(HttpStatus.CONFLICT, "情報が更新されました。最新の状態を確認してください"),
    OPERATION_IN_PROGRESS(HttpStatus.CONFLICT, "処理中です。しばらくしてから確認してください"),
    RATE_LIMITED(HttpStatus.TOO_MANY_REQUESTS, "しばらくしてから再度お試しください"),
    SERVER_ERROR(HttpStatus.INTERNAL_SERVER_ERROR,"サーバーでエラーが発生しました"),

    // ===== A 認証・アカウント（api.md 9.8） =====
    INVALID_CREDENTIALS(HttpStatus.UNAUTHORIZED, "ログインIDまたはパスワードが違います"),
    LOGIN_LOCKED(HttpStatus.TOO_MANY_REQUESTS, "ログインに続けて失敗したため、しばらくログインできません"),
    ACCOUNT_DISABLED(HttpStatus.FORBIDDEN, "このアカウントは利用できません"),
    CLIENT_NOT_ALLOWED(HttpStatus.FORBIDDEN, "このアカウントはここからはログインできません"),
    DEVICE_MISMATCH(HttpStatus.FORBIDDEN, "登録された端末ではありません。担当の先生に連絡してください"),
    DEVICE_LOGIN_BLOCKED(HttpStatus.FORBIDDEN, "端末変更の手続き中のため、この端末ではログインできません"),
    DEVICE_CHANGE_PENDING(HttpStatus.FORBIDDEN, "端末変更の申請が審査中です。承認されるまでお待ちください"),
    CURRENT_PASSWORD_INCORRECT(HttpStatus.UNPROCESSABLE_CONTENT, "今のパスワードが違います"),
    PASSWORD_POLICY_VIOLATION(HttpStatus.UNPROCESSABLE_CONTENT, "新しいパスワードが条件に合いません"),
    DEVICE_REGISTRATION_NOT_ALLOWED(HttpStatus.CONFLICT, "端末を登録できる状態ではありません"),
    DEVICE_ALREADY_REGISTERED(HttpStatus.CONFLICT, "この端末は他の学生が使っています"),

    // ===== H マスタ管理（api.md 12.9） =====
    DUPLICATE(HttpStatus.CONFLICT, "既に登録されています")
    ;


    private final HttpStatus status;
    private final String message;

    /**
     * エラーコードを定義する。
     *
     * @param status  返す HTTP ステータス
     * @param message 既定のメッセージ
     */
    ErrorCode(HttpStatus status, String message) {
        this.status = status;
        this.message = message;
    }

    /**
     * HTTP ステータスを返す。
     *
     * @return このエラーで返す HTTP ステータス
     */
    public HttpStatus getStatus() {
        return status;
    }

    /**
     * 既定のメッセージを返す。
     *
     * @return 画面に出す既定のメッセージ
     */
    public String getMessage() {
        return message;
    }
}
