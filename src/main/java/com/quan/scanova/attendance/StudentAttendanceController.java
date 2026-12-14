package com.quan.scanova.attendance;

import com.quan.scanova.account.AccountRole;
import com.quan.scanova.auth.AllowedRoles;
import com.quan.scanova.auth.AuthContext;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;

/*
      ファイル名：StudentAttendanceController
      作成日：2026/12/10
      作成者：ディンビンクアン
 */
// B-02 GET /api/v1/student/attendances（api.md 13.2）
// セッションとロール（学生だけ）の確認は AuthInterceptor が行う（仮パスワードのまま・端末未登録なら共通エラー。api.md 13.1）
@RestController
@RequestMapping("/student/attendances")
public class StudentAttendanceController {

    private final StudentAttendanceService studentAttendanceService;

    /**
     * コントローラーを作る。
     *
     * @param studentAttendanceService 学生の出席情報のサービス
     */
    public StudentAttendanceController(StudentAttendanceService studentAttendanceService) {
        this.studentAttendanceService = studentAttendanceService;
    }

    /**
     * B-02 自分の出席情報を返す。クエリはすべて任意。日付・数値の形が違うときは BAD_REQUEST。
     *
     * @param auth      ログイン中の利用者
     * @param dateFrom  授業日の範囲の始め（YYYY-MM-DD）
     * @param dateTo    授業日の範囲の終わり（YYYY-MM-DD）
     * @param subjectId 科目ID
     * @param page      ページ（1から）
     * @param size      1ページの件数
     * @return 200 と1ページ分の出席情報
     */
    @AllowedRoles(AccountRole.STUDENT)
    @GetMapping
    public StudentAttendancesResponse findMine(AuthContext auth,
                                               @RequestParam(required = false) LocalDate dateFrom,
                                               @RequestParam(required = false) LocalDate dateTo,
                                               @RequestParam(required = false) Long subjectId,
                                               @RequestParam(required = false) Integer page,
                                               @RequestParam(required = false) Integer size) {
        return studentAttendanceService.findMine(auth, dateFrom, dateTo, subjectId, page, size);
    }
}
