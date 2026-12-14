package com.quan.scanova.admin;

import com.quan.scanova.common.Profile;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;

/*
      ファイル名：Admin
      作成日：2026/12/03
      作成者：ディンビンクアン
 */
// 管理者情報（admins。db.md 4.6）。今は A-01 で使う列だけを持つ（ほかの列は J-01〜J-03 を作るときに足す）
// 停止は accounts.status = DISABLED で表すので、このテーブルに状態の列はない
@Getter
@Entity
@Table(name = "admins")
public class Admin implements Profile {

    @Id
    @Column(name = "admin_id")
    private Long adminId;

    @Column(name = "account_id", nullable = false)
    private Long accountId;

    @Column(name = "last_name", nullable = false)
    private String lastName;

    @Column(name = "first_name", nullable = false)
    private String firstName;

    /**
     * JPA が使うコンストラクタ。
     */
    protected Admin() {}

    /**
     * 管理者は在職の状態を持たないので、いつも true（停止は accounts.status = DISABLED で別に確かめる）。
     *
     * @return いつも true
     */
    @Override
    public boolean isLoginAllowed() {
        return true;
    }
}
