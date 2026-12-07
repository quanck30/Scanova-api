package com.quan.scanova.auth;

import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/*
      ファイル名：StudentDeviceController
      作成日：2026/12/07
      作成者：ディンビンクアン
 */
// A-05 端末登録（api.md 9.7）。A グループだが、パスが /student で始まるので AuthController とは分ける
@RestController
@RequestMapping("/student")
public class StudentDeviceController {

    private final AuthService authService;

    /**
     * コントローラーを作る。
     *
     * @param authService 認証のサービス
     */
    public StudentDeviceController(AuthService authService) {
        this.authService = authService;
    }

    /**
     * A-05 POST /api/v1/student/device 端末登録（api.md 9.7）。ボディはない。
     * A-01 で送られ、セッションに記録した端末識別情報を登録する。応答は A-03 と同じ形（nextAction = NONE）。
     * nextAction が REGISTER_DEVICE のセッションで呼ぶ API（api.md 9.2）。
     * NONE のセッションも通す（二度押しで、このセッションで既に登録済みなら同じ応答を返すため。それ以外は
     * サービスで DEVICE_REGISTRATION_NOT_ALLOWED にする）。
     *
     * @param auth ログイン中の利用者（AuthInterceptor が確かめたもの）
     * @return 200 とログイン状態
     */
    @PostMapping("/device")
    @AllowedNextActions(NextAction.REGISTER_DEVICE)
    public LoginResponse registerDevice(AuthContext auth) {
        return authService.registerDevice(auth);
    }
}
