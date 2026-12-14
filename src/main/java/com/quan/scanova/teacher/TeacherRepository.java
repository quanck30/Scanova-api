package com.quan.scanova.teacher;

import com.quan.scanova.common.ProfileRepository;

/*
      ファイル名：TeacherRepository
      作成日：2026/12/03
      作成者：ディンビンクアン
 */
// findByAccountId は ProfileRepository から受け継ぐ
public interface TeacherRepository extends ProfileRepository<Teacher> {
}
