package com.quan.scanova.subject;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;

/*
      ファイル名：Subject
      作成日：2026/12/10
      作成者：ディンビンクアン
 */
// 科目（subjects。db.md 5.1）。今は QR 発行・読取の応答に出す科目名だけを持つ（ほかの列は H-12〜H-14 を作るときに足す）
@Getter
@Entity
@Table(name = "subjects")
public class Subject {

    @Id
    @Column(name = "subject_id")
    private Long subjectId;

    @Column(name = "subject_name", nullable = false)
    private String subjectName;

    /**
     * JPA が使うコンストラクタ。
     */
    protected Subject() {}
}
