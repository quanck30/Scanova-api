package com.quan.scanova.account;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

/*
      ファイル名：AccountRepository
      作成日：2026/12/03
      作成者：ディンビンクアン
 */
public interface AccountRepository extends JpaRepository<Account, Long> {

    /**
     * ログインIDでアカウントを探す（A-01 ログイン）。
     * メソッド名から Spring Data JPA が {@code SELECT ... FROM accounts WHERE login_id = ?} を作る。
     *
     * @param loginId ログインID（学籍番号・TC001・TA001・SA001 など）
     * @return 見つかったアカウント。ないときは空
     */
    Optional<Account> findByLoginId(String loginId);
}
