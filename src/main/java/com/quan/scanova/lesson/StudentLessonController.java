package com.quan.scanova.lesson;

import com.quan.scanova.auth.AuthContext;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;

/*
      ファイル名：StudentLessonController
      作成日：2026/12/10
      作成者：ディンビンクアン
 */
// B-03 GET /api/v1/student/lesson-sessions?date=YYYY-MM-DD（api.md 13.3）
// セッションの確認は AuthInterceptor が行う（仮パスワードのまま・端末未登録なら共通エラー。api.md 13.1）
@RestController
@RequestMapping("/student/lesson-sessions")
public class StudentLessonController {

    private final StudentLessonService studentLessonService;

    /**
     * コントローラーを作る。
     *
     * @param studentLessonService 学生の授業回のサービス
     */
    public StudentLessonController(StudentLessonService studentLessonService) {
        this.studentLessonService = studentLessonService;
    }

    /**
     * B-03 指定日の自分の授業回を返す。date がない・形が違うときは BAD_REQUEST。
     *
     * @param auth ログイン中の利用者
     * @param date 授業日（YYYY-MM-DD）
     * @return 200 とその日の授業回
     */
    @GetMapping
    public StudentLessonsResponse findByDate(AuthContext auth, @RequestParam LocalDate date) {
        return studentLessonService.findByDate(auth, date);
    }
}
