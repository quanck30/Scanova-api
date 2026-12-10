# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

# Scanova バックエンド（scanova-api）
QRコードによる出席管理システムのAPI（Spring Boot）。学生アプリ（Android）と、先生・管理者・システム管理者のWeb（React）から呼ばれる。

## 設計書（実装の正本。推測せず、必ずここを読む）
- 業務ルール（BR）: @docs/requirements/03-business-rules.md
- DB設計: @docs/design/db.md
- API設計: @docs/design/api.md
- OpenAPI（機械可読版）: docs/design/openapi.yaml。api.md と食い違うときは api.md を正とする
- 用語・機能要件は必要なときに読む: docs/requirements/02-glossary.md, docs/requirements/04-functions.md
設計書に書いていないこと・矛盾があれば、実装せずに質問すること。
docs/ は Notion から書き出したコピー。編集しない（直すときは人間が Notion を直して書き出し直す）。

## 技術
Java 21 / Spring Boot 4.1 / Maven / PostgreSQL / Flyway / Spring Data JPA / Bean Validation / JUnit 5 + Testcontainers / Docker Compose
Spring Boot 4 の書き方に合わせること（3.x 向けの古い書き方をしない）。例：starter は `spring-boot-starter-webmvc`（`-web` ではない）、テスト用 starter は `*-test`（`spring-boot-starter-webmvc-test` など）、Testcontainers は `org.testcontainers.postgresql.PostgreSQLContainer`。
ルートパッケージは `com.quan.scanova`。

## コマンド
Windows（PowerShell）では `./mvnw` の代わりに `.\mvnw.cmd` を使う。
- 全部起動: `docker compose up`（リポジトリ直下の docker-compose.yml。設定は .env から読む。.env.example をコピーして作る）
- DB だけ起動（アプリは IDE から動かす）: `docker compose up db` → `./mvnw spring-boot:run`
- Docker の PostgreSQL を Testcontainers で立ててアプリを起動（compose 不要）: `./mvnw spring-boot:test-run`（`TestScanovaApiApplication` を使う）
- テスト: `./mvnw test`
- テスト1つだけ: `./mvnw test -Dtest=クラス名` / `./mvnw test -Dtest=クラス名#メソッド名`
テストは Testcontainers で PostgreSQL を起動するため、Docker が動いている必要がある。`@SpringBootTest` のテストは `@Import(TestcontainersConfiguration.class)` を付ける。

## 設計の要点（複数の設計書にまたがる前提）
- 認証はサーバー側セッション（auth_sessions。DB にはセッションIDの SHA-256 だけ保存）。JWT は使わない。学生アプリは `Authorization: Bearer`、Web は HttpOnly Cookie＋`X-CSRF-Token`。
- ロールは STUDENT / TEACHER / ADMIN / SYSTEM_ADMIN。権限（ロール＋担当範囲）は毎回サーバーで検証する。SYSTEM_ADMIN は A と J の API だけ。
- セッションの nextAction（CHANGE_PASSWORD / REGISTER_DEVICE）の間は、許可された API 以外で共通エラーを返す（api.md 9.2）。
- 出席情報（attendances）は授業回の生成時に「未登録」で全員分作り、QR登録・先生の修正・申請承認・自動欠席はすべてその行の更新で表す。既存の結果を上書きしない条件付き UPDATE が基本。
- 更新競合は `version` 列の楽観的ロック（`WHERE id = ? AND version = ?`、0件なら CONFLICT_STALE）。ただし公欠の操作（G-04 公欠承認・G-05・G-08）は管理者優先で version を確かめない。
- 再送対策は `Idempotency-Key` ＋ operation_results（B-01・B-04・D-03・G-04・G-05・G-07・G-08）。それ以外の API では使わない。
- 各 API の「検証順序」の表は、返すエラーの優先順位そのもの。順番どおりに実装する。
- 状態値は PostgreSQL の ENUM（db.md 9.5）。画面に出す値は code_labels から `xxxLabel` を組で返す。
- 日時は DB に UTC で保存し、API では +09:00 付き ISO 8601 で返す。授業日・時限は日本時間の暦日で扱う。Java の型は、timestamptz の列は `Instant`／`OffsetDateTime`、DATE・TIME の列は `LocalDate`・`LocalTime` にする（`LocalDateTime` は使わない。`hibernate.jdbc.time_zone` は設定しない：TIME の列までずれるため）。
- QR更新・受付終了・自動欠席はサーバーの時刻処理で行い、Web には SSE（E-01）で配る。サーバーは1台前提（イベントはメモリ上で配る）。
- 監査ログ（audit_logs）は追記のみ。QR登録は audit_logs に書かない（attendances.qr_registered_at で表す）。

## ルール
- DBの変更は Flyway のマイグレーション（src/main/resources/db/migration）だけで行う。既存のマイグレーションを直すか新しい版を足すかは開発者が判断する（エージェントは指摘しない。DB の変更が必要になったときだけ伝える）
- APIのエラーは api.md 2.3・2.4 の形式とコードを使う
- 関数（メソッド・コンストラクタ）のコメントは Javadoc 形式 `/** … */` で書く（`//` は使わない）。1行目に何をする関数かを書き、引数はすべて `@param`、戻り値は `@return` で説明する（void・コンストラクタは `@return` なし）。`@Valid` のように `@` で始まる語は `{@code @Valid}` と書く（Javadoc のタグと解釈されるため）
- 1つのAPIを作ったら、BRの条件を確かめるテストも書く
- コミット前にテストを通す
- 作業を始める前とコミットの前に、今のブランチを確認する。作業内容がそのブランチの目的と違うときは、作業内容に合う新しいブランチを切ってから行う（main では作業しない）
- ファイルを作成・変更したら、その都度、開発者が横で読めるように IntelliJ で開く（起動中の IntelliJ に渡す：`Start-Process -FilePath "C:\Users\2250383\AppData\Local\Programs\IntelliJ IDEA Ultimate 2025.3\bin\idea64.exe" -ArgumentList '"<ファイルの絶対パス>"'`）
- 秘密情報（パスワードなど）はコミットしない。.env に置き、.env.example だけコミットする
- やってはいけない: 設計書にないAPI・テーブルの追加、テストの削除・無効化、docs/ の編集

## サブエージェント（.claude/agents/）
- `implementer`: 指示された API・機能の実装コードだけを書く（テストは書かない）
- `spec-reviewer`: 実装の変更後、コードが設計書と一致しているか確認する（修正はしない）
- `blackbox-tester`: API を1本実装したあと、設計書だけを根拠に結合テストを書いて実行する（src/main/ は読まない）

### 実装の進め方（コードを書く依頼のとき）
メインのエージェントは自分でコード・テストを書かず、次の順にサブエージェントへ任せて結果をまとめる。
1. `implementer` に実装を任せる（API ID・関係する BR を渡す）。
2. 実装が終わったら、同じ依頼内容で `blackbox-tester` にテストを書いて実行させる（設計書だけが根拠）。
3. `spec-reviewer` に、変更したコードをレビューさせる。
4. テストの失敗が実装の誤りによるもの、またはレビューで重大度「高」「中」のずれがあれば、その内容を `implementer` に渡して直させ、2〜3 をやり直す（最大2回）。
5. テストがすべて通り、レビューに「高」「中」が残っていないときだけ「完了」と報告する。それ以外は「未完了」とし、残っている問題と「設計書に記載なし」の点（人間が決めること）を一覧で報告する。
