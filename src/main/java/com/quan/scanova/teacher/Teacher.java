package com.quan.scanova.teacher;

import com.quan.scanova.common.ActiveStatus;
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
      ファイル名：Teacher
      作成日：2026/12/03
      作成者：ディンビンクアン
 */
// 先生情報（teachers。db.md 4.4）。今は A-01 で使う列だけを持つ（ほかの列は H-05〜H-08 を作るときに足す）
@Getter
@Entity
@Table(name = "teachers")
public class Teacher implements Profile {

    @Id
    @Column(name = "teacher_id")
    private Long teacherId;

    @Column(name = "account_id", nullable = false)
    private Long accountId;

    @Column(name = "last_name", nullable = false)
    private String lastName;

    @Column(name = "first_name", nullable = false)
    private String firstName;

    // INACTIVE（退職など）はログインできない（api.md 9.3）
    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.NAMED_ENUM)
    @Column(name = "employment_status", nullable = false)
    private ActiveStatus employmentStatus;

    /**
     * JPA が使うコンストラクタ。
     */
    protected Teacher() {}

    /**
     * 在職中（ACTIVE）ならログインできる。利用停止（INACTIVE）はできない（api.md 9.3）。
     *
     * @return 在職中なら true
     */
    @Override
    public boolean isLoginAllowed() {
        return employmentStatus == ActiveStatus.ACTIVE;
    }
}
