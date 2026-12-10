package com.quan.scanova.schoolclass;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;

/*
      ファイル名：SchoolClass
      作成日：2026/12/10
      作成者：ディンビンクアン
 */
// クラス（classes。db.md 4.5）。class は Java の予約語なので SchoolClass とする
// 今は QR 発行の応答に出すクラス名だけを持つ（ほかの列は H-09〜H-11 を作るときに足す）
@Getter
@Entity
@Table(name = "classes")
public class SchoolClass {

    @Id
    @Column(name = "class_id")
    private Long classId;

    // 例：SK2A
    @Column(name = "class_code", nullable = false)
    private String classCode;

    // 例：開発研究2 A
    @Column(name = "class_name", nullable = false)
    private String className;

    /**
     * JPA が使うコンストラクタ。
     */
    protected SchoolClass() {}
}
