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
    NONE;             // 通常

    /**
     * 次に何をするかを決める（api.md 9.2）。仮パスワードの変更が、端末登録より先。
     * A-01（ログイン）と、毎回のセッションの検証（SessionAuthenticator）の両方で使う。
     *
     * @param mustChangePassword 仮パスワードのままか
     * @param isStudent          学生か
     * @param hasDevice          セッションに登録端末が紐付いているか
     * @return nextAction
     */
    public static NextAction decide(boolean mustChangePassword, boolean isStudent, boolean hasDevice) {
        if (mustChangePassword) {
            return CHANGE_PASSWORD;
        }
        if (isStudent && !hasDevice) {
            return REGISTER_DEVICE;
        }
        return NONE;
    }
}
