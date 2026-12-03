package com.quan.scanova.common;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.repository.NoRepositoryBean;

import java.util.Optional;

/*
      ファイル名：ProfileRepository
      作成日：2026/12/03
      作成者：ディンビンクアン
 */
// プロフィールの Repository の親。StudentRepository・TeacherRepository・AdminRepository が継承する
// {@code @NoRepositoryBean}：この親そのものは Bean にしない（子の3つだけを Spring Data が作る）
@NoRepositoryBean
public interface ProfileRepository<T extends Profile> extends JpaRepository<T, Long> {

    /**
     * アカウントIDでプロフィールを探す（account_id は UNIQUE なので最大1件）。
     * 子の Repository ごとに、Spring Data がそのテーブルへの問い合わせを作る。
     *
     * @param accountId アカウントID
     * @return プロフィール。ないときは空
     */
    Optional<T> findByAccountId(Long accountId);
}
