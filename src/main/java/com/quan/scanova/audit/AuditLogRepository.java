package com.quan.scanova.audit;

import org.springframework.data.jpa.repository.JpaRepository;

/*
      ファイル名：AuditLogRepository
      作成日：2026/12/07
      作成者：ディンビンクアン
 */
// 操作履歴は追記のみ（save で INSERT するだけ。更新・削除には使わない。db.md 8.1）
public interface AuditLogRepository extends JpaRepository<AuditLog, Long> {
}
