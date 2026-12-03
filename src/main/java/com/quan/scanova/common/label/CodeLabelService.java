package com.quan.scanova.common.label;

import org.springframework.stereotype.Service;

/*
      ファイル名：CodeLabelService
      作成日：2026/12/03
      作成者：ディンビンクアン
 */
// 状態値のコードから、画面に出す日本語ラベルを引く（api.md 2.1・db.md 8.3）
// 応答では status と statusLabel のように、コードとラベルを組で返す
@Service
public class CodeLabelService {

    private final CodeLabelRepository codeLabelRepository;

    /**
     * サービスを作る。
     *
     * @param codeLabelRepository 表示ラベルの Repository
     */
    public CodeLabelService(CodeLabelRepository codeLabelRepository) {
        this.codeLabelRepository = codeLabelRepository;
    }

    /**
     * コードの日本語ラベルを返す。
     * 例：label("account_role", "TEACHER") → "先生"
     *
     * @param enumType ENUM 型名（code_labels.enum_type。例：account_role）
     * @param code     コード（例：TEACHER）
     * @return 日本語ラベル
     * @throws IllegalStateException code_labels に行がないとき（初期データの抜け。SERVER_ERROR になり、ログに残る）
     */
    public String label(String enumType, String code) {
        return codeLabelRepository.findById(new CodeLabel.Key(enumType, code))
                .map(CodeLabel::getLabelJa)
                .orElseThrow(() -> new IllegalStateException(
                        "code_labels にラベルがありません: " + enumType + "." + code));
    }

    /**
     * Java の enum の値の日本語ラベルを返す（name() をコードとして使う）。
     * 例：label("account_role", AccountRole.TEACHER) → "先生"
     *
     * @param enumType ENUM 型名（code_labels.enum_type）
     * @param code     enum の値。null なら null を返す（例：端末がない学生の usageStatus）
     * @return 日本語ラベル。code が null なら null
     */
    public String label(String enumType, Enum<?> code) {
        if (code == null) {
            return null;
        }
        return label(enumType, code.name());
    }
}
