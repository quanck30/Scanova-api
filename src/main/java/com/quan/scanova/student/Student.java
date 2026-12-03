package com.quan.scanova.student;

import com.quan.scanova.common.Profile;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

/*
      ファイル名：Student
      作成日：2026/12/03
      作成者：ディンビンクアン
 */
// 学生情報（students。db.md 4.3）。今は A-01 で使う列だけを持つ（ほかの列は H-01〜H-04 を作るときに足す）
@Getter
@Entity
@Table(name = "students")
public class Student implements Profile {

    @Id
    @Column(name = "student_id")
    private Long studentId;

    @Column(name = "account_id", nullable = false)
    private Long accountId;

    @Column(name = "last_name", nullable = false)
    private String lastName;

    @Column(name = "first_name", nullable = false)
    private String firstName;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.NAMED_ENUM)
    @Column(name = "enrollment_status", nullable = false)
    private EnrollmentStatus enrollmentStatus;

    /**
     * JPA が使うコンストラクタ。
     */
    protected Student() {}

    /**
     * 在籍中（ENROLLED）ならログインできる。退学・卒業はできない（api.md 9.3）。
     *
     * @return 在籍中なら true
     */
    @Override
    public boolean isLoginAllowed() {
        return enrollmentStatus == EnrollmentStatus.ENROLLED;
    }
}
