package com.quan.scanova.common.error;

/*
      ファイル名：GlobalExceptionHandler
      作成日：2026/11/27
      作成者：ディンビンクアン
 */

import com.quan.scanova.auth.SessionAuthenticator;
import com.quan.scanova.auth.SessionCookies;
import jakarta.servlet.http.HttpServletRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import java.util.List;

// 例外を api.md 2.3 の形のエラー応答に変える
@RestControllerAdvice
public class GlobalExceptionHandler {
    private static final Logger logger = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    /**
     * 業務エラー（Service や AuthInterceptor が投げる ApiException）をエラー応答に変える。
     * SESSION_INVALID のとき、Web（Bearer でない）には Max-Age=0 の Cookie を送って消す（api.md 9.2）。
     *
     * @param ex      業務エラー
     * @param request HTTP リクエスト（Web かどうかを見るため）
     * @return ErrorCode に合わせたエラー応答
     */
    @ExceptionHandler(ApiException.class)
    public ResponseEntity<ErrorResponse> handleApi(ApiException ex, HttpServletRequest request) {
        ResponseEntity<ErrorResponse> response = build(ex.getErrorCode(), ex.getMessage(), ex.getDetails());
        if (ex.getErrorCode() == ErrorCode.SESSION_INVALID && !SessionAuthenticator.usesBearer(request)) {
            return ResponseEntity.status(response.getStatusCode())
                    .header(HttpHeaders.SET_COOKIE, SessionCookies.clear().toString())
                    .body(response.getBody());
        }
        return response;
    }

    /**
     * {@code @Valid} で弾かれた入力を BAD_REQUEST の応答に変える。
     *
     * @param ex 入力チェックの例外
     * @return 項目ごとの理由（field・reason）を details に入れたエラー応答
     */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErrorResponse> handleValidation(MethodArgumentNotValidException ex) {
        List<ErrorResponse.FieldError> details = ex.getBindingResult().getFieldErrors().stream()
                .map(fe -> new ErrorResponse.FieldError(fe.getField(), fe.getDefaultMessage()))
                .toList();
        return build(ErrorCode.BAD_REQUEST, ErrorCode.BAD_REQUEST.getMessage(),  details);
    }

    /**
     * 読めないリクエストボディ（JSON の形の誤り、型の違い、ボディなし）を BAD_REQUEST の応答に変える。
     * @param ex ボディを読めなかった例外
     * @return details なしのエラー応答
     */
    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ErrorResponse> handleNotReadable(HttpMessageNotReadableException ex) {
        return build(ErrorCode.BAD_REQUEST, ErrorCode.BAD_REQUEST.getMessage(), null);
    }

    /**
     * パス変数・クエリの型が違うとき（例：/students/abc）を BAD_REQUEST の応答に変える。
     *
     * @param ex 型を変換できなかった例外
     * @return details なしのエラー応答
     */
    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<ErrorResponse> handleTypeMismatch(MethodArgumentTypeMismatchException ex) {
        return build(ErrorCode.BAD_REQUEST, ErrorCode.BAD_REQUEST.getMessage(), null);
    }

    /**
     * ほかのハンドラーで扱わない例外を応答に変える。
     * Spring が投げる 4xx の例外（パスがない、必須のクエリがないなど）は 404・400 にし、
     * それ以外の想定外の例外はスタックトレースをログに出して SERVER_ERROR にする（応答には中身を出さない）。
     *
     * @param ex 例外
     * @return エラー応答
     */
    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorResponse> handleUnexpected(Exception ex) {
        if (ex instanceof org.springframework.web.ErrorResponse springError) {
            HttpStatusCode status = springError.getStatusCode();
            if (status.value() == HttpStatus.NOT_FOUND.value()) {
                return build(ErrorCode.NOT_FOUND, ErrorCode.NOT_FOUND.getMessage(), null);
            }
            if (status.value() == HttpStatus.BAD_REQUEST.value()) {
                return build(ErrorCode.BAD_REQUEST, ErrorCode.BAD_REQUEST.getMessage(), null);
            }
            if (status.is4xxClientError()) {
                // TODO: 405・415 などのコードを api.md 2.4 に足したら ErrorCode に追加して置き換える
                return ResponseEntity.status(status)
                        .body(ErrorResponse.of(ErrorCode.BAD_REQUEST, ErrorCode.BAD_REQUEST.getMessage(), null));
            }
        }
        logger.error("想定外のエラー", ex);
        return build(ErrorCode.SERVER_ERROR, ErrorCode.SERVER_ERROR.getMessage(), null);
    }

    /**
     * api.md 2.3 の形のエラー応答を作る。
     *
     * @param errorCode    エラーコード（HTTP ステータスもここから決まる）
     * @param errorMessage 画面に出すメッセージ
     * @param details      項目ごとの理由など。不要なら null（応答に details を出さない）
     * @return エラー応答
     */
    private ResponseEntity<ErrorResponse> build(ErrorCode errorCode, String errorMessage, Object details) {
       return ResponseEntity
               .status(errorCode.getStatus())
               .body(ErrorResponse.of(errorCode, errorMessage, details));

    }
}
