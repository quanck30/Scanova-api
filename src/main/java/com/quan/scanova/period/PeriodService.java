package com.quan.scanova.period;

import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/*
      ファイル名：PeriodService
      作成日：2026/11/26
      作成者：ディンビンクアン
 */

// H-29 時限の一覧
@Service
public class PeriodService {
    private final PeriodRepository periodRepository;

    /**
     * サービスを作る。
     *
     * @param periodRepository 時限のリポジトリ
     */
    public PeriodService(PeriodRepository periodRepository){
        this.periodRepository = periodRepository;
    }

    /**
     * 時限の一覧を時限番号の順で返す。
     *
     * @return 時限の一覧
     */
    @Transactional(readOnly = true)
    public List<PeriodResponse> findAll() {
        return periodRepository.findAll(Sort.by("periodNo"))
                .stream()
                .map(PeriodResponse::from)
                .toList();
    }
}
