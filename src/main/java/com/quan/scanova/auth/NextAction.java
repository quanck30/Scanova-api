package com.quan.scanova.auth;

/*
      ファイル名：NextAction
      作成日：2026/12/03
      作成者：ディンビンクアン
 */

// セッションの状態（api.md 9.2）。DB の ENUM ではなく、A-01・A-03 がセッションとアカウントから作る値
// 画面のラベルは code_labels の enum_type = next_action（db.md 8.3。V2 で登録済み）
public enum NextAction {
    CHANGE_PASSWORD,  // パスワードの設定が必要（仮パスワードのまま。A-02・A-03・A-04 だけ使える）
    REGISTER_DEVICE,  // 端末の登録が必要（学生で有効な登録端末がない。A-02・A-03・A-05 だけ使える）
    NONE              // 通常
}
