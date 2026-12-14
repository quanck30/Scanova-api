package com.quan.scanova.course;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;

/*
      ファイル名：Course
      作成日：2026/12/10
      作成者：ディンビンクアン
 */
// 授業（courses。db.md 5.2）。科目×クラス×担当先生
// 今は担当の確認（BR-004）と応答に使う列だけを持つ（ほかの列は H-15〜H-18 を作るときに足す）
@Getter
@Entity
@Table(name = "courses")
public class Course {

    @Id
    @Column(name = "course_id")
    private Long courseId;

    @Column(name = "subject_id", nullable = false)
    private Long subjectId;

    @Column(name = "class_id", nullable = false)
    private Long classId;

    // 担当先生。管理者が代理発行しても変わらない（BR-007）
    @Column(name = "teacher_id", nullable = false)
    private Long teacherId;

    /**
     * JPA が使うコンストラクタ。
     */
    protected Course() {}
}
