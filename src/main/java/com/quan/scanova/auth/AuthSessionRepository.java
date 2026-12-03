package com.quan.scanova.auth;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

/*
      ファイル名：AuthSessionRepository
      作成日：2026/12/03
      作成者：ディンビンクアン
 */
public interface AuthSessionRepository extends JpaRepository<AuthSession, String> {

    /**
     * アカウントの、まだ失効させていないセッションを探す。
     * 学生のログイン（A-01）で他のセッションを LOGIN_ELSEWHERE で失効させるときや、
     * パスワード変更（A-04）で全セッションを失効させるときに使う。
     * INDEX (account_id, revoked_at)（db.md 4.2）で引ける。
     *
     * @param accountId アカウントID
     * @return revoked_at が NULL のセッション（有効期限が過ぎたものも含む）
     */
    List<AuthSession> findByAccountIdAndRevokedAtIsNull(Long accountId);
}
