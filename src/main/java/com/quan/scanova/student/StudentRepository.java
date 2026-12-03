package com.quan.scanova.student;

import com.quan.scanova.common.ProfileRepository;

/*
      ファイル名：StudentRepository
      作成日：2026/12/03
      作成者：ディンビンクアン
 */
// findByAccountId は ProfileRepository から受け継ぐ
public interface StudentRepository extends ProfileRepository<Student> {
}
