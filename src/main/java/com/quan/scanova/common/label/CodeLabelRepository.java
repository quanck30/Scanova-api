package com.quan.scanova.common.label;

import org.springframework.data.jpa.repository.JpaRepository;

/*
      ファイル名：CodeLabelRepository
      作成日：2026/12/03
      作成者：ディンビンクアン
 */
// 1件のラベルは findById(new CodeLabel.Key("account_role", "TEACHER")) で引く（主キーなので追加のメソッドは要らない）
public interface CodeLabelRepository extends JpaRepository<CodeLabel, CodeLabel.Key> {
}
