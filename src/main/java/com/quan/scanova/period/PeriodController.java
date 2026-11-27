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

    public PeriodController(PeriodService periodService) {
        this.periodService = periodService;
    }

    // TODO: セッションの検証と、ADMIN 以外は FORBIDDEN。認証を作るときに足す
    @GetMapping
    public List<PeriodResponse> findAll() {
        return periodService.findAll();
    }
}
