package com.quan.scanova.auth;

import jakarta.validation.Valid;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/*
      ファイル名：AuthController
      作成日：2026/12/03
      作成者：ディンビンクアン
 */
// A 認証・アカウント（api.md 9）。今は A-01 ログインだけ
@RestController
@RequestMapping("/auth")
public class AuthController {

    // Web のセッションを入れる Cookie の名前（api.md 9.2。Spring 標準の JSESSIONID は使わない）
    public static final String SESSION_COOKIE = "SCANOVA_SESSION";

    private final AuthService authService;

    /**
     * コントローラーを作る。
     *
     * @param authService 認証のサービス
     */
    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    /**
     * A-01 POST /api/v1/auth/login ログイン。
     * アプリにはボディの sessionToken でセッションIDを渡す。
     * Web にはボディに入れず、Set-Cookie で渡す（JavaScript から読めない HttpOnly の Cookie にするため）。
     *
     * @param request リクエストボディ（{@code @Valid} で形を確かめる。外れたら BAD_REQUEST）
     * @return 200 とログインの応答。Web は Set-Cookie 付き
     */
    @PostMapping("/login")
    public ResponseEntity<LoginResponse> login(@Valid @RequestBody LoginRequest request) {
        AuthService.LoginResult result = authService.login(request);

        if (request.client() == SessionClient.APP) {
            return ResponseEntity.ok(result.response());
        }
        return ResponseEntity.ok()
                .header(HttpHeaders.SET_COOKIE, sessionCookie(result.sessionToken()).toString())
                .body(result.response());
    }

    /**
     * Web のセッション Cookie を作る（api.md 9.2）。
     * 例：SCANOVA_SESSION=kTn3…; Path=/api; Secure; HttpOnly; SameSite=Lax
     * Max-Age・Expires は付けない（ブラウザを閉じると消える。有効期限はサーバーが auth_sessions で判定する）。
     *
     * @param sessionToken セッションID本体
     * @return Set-Cookie に入れる Cookie
     */
    private ResponseCookie sessionCookie(String sessionToken) {
        return ResponseCookie.from(SESSION_COOKIE, sessionToken)
                .path("/api")
                .httpOnly(true)
                .secure(true)
                .sameSite("Lax")
                .build();
    }
}
