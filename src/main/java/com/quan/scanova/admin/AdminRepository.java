package com.quan.scanova.admin;

import com.quan.scanova.common.ProfileRepository;

/*
      ファイル名：AdminRepository
      作成日：2026/12/03
      作成者：ディンビンクアン
 */
// findByAccountId は ProfileRepository から受け継ぐ
public interface AdminRepository extends ProfileRepository<Admin> {
}
