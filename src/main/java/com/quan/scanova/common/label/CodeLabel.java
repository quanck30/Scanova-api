package com.quan.scanova.common.label;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import jakarta.persistence.Table;
import lombok.Getter;

import java.io.Serializable;

/*
      ファイル名：CodeLabel
      作成日：2026/12/03
      作成者：ディンビンクアン
 */
// 表示ラベル（code_labels。db.md 8.3）。状態値のコードと、画面に出す日本語名の組
// 例：(account_role, TEACHER) → 先生。主キーは enum_type と code の2列（複合キー）
@Getter
@Entity
@Table(name = "code_labels")
@IdClass(CodeLabel.Key.class)
public class CodeLabel {

    // ENUM 型名（例：account_role・next_action）
    @Id
    @Column(name = "enum_type")
    private String enumType;

    // ENUM の値（例：TEACHER）
    @Id
    @Column(name = "code")
    private String code;

    // 画面に表示する名前（例：先生）
    @Column(name = "label_ja", nullable = false)
    private String labelJa;

    // 選択肢を並べる順
    @Column(name = "sort_order", nullable = false)
    private short sortOrder;

    /**
     * JPA が使うコンストラクタ（ラベルは初期データだけで、アプリからは作らない）。
     */
    protected CodeLabel() {}

    // 複合キーの型。{@code @IdClass} で使い、Repository の findById にもこの型で渡す
    // フィールド名と型はエンティティの {@code @Id} の2つと同じにする
    public record Key(String enumType, String code) implements Serializable {
    }
}
