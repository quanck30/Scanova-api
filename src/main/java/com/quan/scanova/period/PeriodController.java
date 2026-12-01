package com.quan.scanova.period;

/*
      ファイル名：PeriodController
      作成日：2026/11/26
      作成者：ディンビンクアン
 */

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

// H-29 GET /api/v1/admin/periods
@RestController
@RequestMapping("/admin/periods")
public class PeriodController {
    private final PeriodService periodService;

    /**
     * コントローラーを作る。
     *
     * @param periodService 時限のサービス
     */
    public PeriodController(PeriodService periodService) {
        this.periodService = periodService;
    }

    /**
     * H-29 時限の一覧を返す。
     * TODO: セッションの検証と、ADMIN 以外は FORBIDDEN。認証を作るときに足す
     *
     * @return 時限の一覧（時限番号の順。5件）
     */
    @GetMapping
    public List<PeriodResponse> findAll() {
        return periodService.findAll();
    }
}
