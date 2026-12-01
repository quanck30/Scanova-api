package com.quan.scanova.common.error;

import com.quan.scanova.TestcontainersConfiguration;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.Map;

import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/*
      ファイル名：GlobalExceptionHandlerTest
      作成日：2026/12/01
      作成者：ディンビンクアン
 */
// エラー応答の形（api.md 2.3）とコード（api.md 2.4）
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class GlobalExceptionHandlerTest {

    /** アプリ全体（/api/v1 の実際のパス）を呼ぶ */
    @Autowired
    private MockMvc mockMvc;

    /** テスト用のコントローラーと GlobalExceptionHandler だけを呼ぶ */
    private MockMvc errorMockMvc;

    /**
     * テスト用のコントローラーに GlobalExceptionHandler を付けた MockMvc を作る。
     */
    @BeforeEach
    void setUp() {
        errorMockMvc = MockMvcBuilders.standaloneSetup(new ErrorTestController())
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    /**
     * 業務エラーは ErrorCode の HTTP ステータスとコード・既定のメッセージで返り、details は出ない。
     *
     * @throws Exception MockMvc の呼び出しに失敗したとき
     */
    @Test
    void 業務エラーはErrorCodeのステータスとコードで返る() throws Exception {
        errorMockMvc.perform(get("/test/api-error"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error.code").value("NOT_FOUND"))
                .andExpect(jsonPath("$.error.message").value("対象が見つかりません"))
                .andExpect(jsonPath("$.error.details").doesNotExist());
    }

    /**
     * details を付けた業務エラーは、details をそのまま返す。
     *
     * @throws Exception MockMvc の呼び出しに失敗したとき
     */
    @Test
    void 業務エラーのdetailsはそのまま返る() throws Exception {
        errorMockMvc.perform(get("/test/api-error-details"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error.code").value("DUPLICATE"))
                .andExpect(jsonPath("$.error.details.existingId").value(12));
    }

    /**
     * 入力チェックで弾かれたら BAD_REQUEST で、details に項目ごとの理由が入る。
     *
     * @throws Exception MockMvc の呼び出しに失敗したとき
     */
    @Test
    void 入力チェックの誤りは項目ごとの理由をdetailsに入れて返す() throws Exception {
        errorMockMvc.perform(post("/test/body")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error.code").value("BAD_REQUEST"))
                .andExpect(jsonPath("$.error.message").value("入力内容を確認してください"))
                .andExpect(jsonPath("$.error.details[0].field").value("lastName"))
                .andExpect(jsonPath("$.error.details[0].reason").value("必須です"));
    }

    /**
     * JSON の形が壊れていたら BAD_REQUEST で、details は出ない。
     *
     * @throws Exception MockMvc の呼び出しに失敗したとき
     */
    @Test
    void 読めないJSONはBAD_REQUEST() throws Exception {
        errorMockMvc.perform(post("/test/body")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{ \"lastName\": "))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error.code").value("BAD_REQUEST"))
                .andExpect(jsonPath("$.error.details").doesNotExist());
    }

    /**
     * パス変数の型が違ったら BAD_REQUEST。
     *
     * @throws Exception MockMvc の呼び出しに失敗したとき
     */
    @Test
    void パス変数の型が違うとBAD_REQUEST() throws Exception {
        errorMockMvc.perform(get("/test/path/abc"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error.code").value("BAD_REQUEST"));
    }

    /**
     * 必須のクエリがなかったら BAD_REQUEST。
     *
     * @throws Exception MockMvc の呼び出しに失敗したとき
     */
    @Test
    void 必須のクエリがないとBAD_REQUEST() throws Exception {
        errorMockMvc.perform(get("/test/query"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error.code").value("BAD_REQUEST"));
    }

    /**
     * 想定外の例外は SERVER_ERROR で、例外の中身を応答に出さない。
     *
     * @throws Exception MockMvc の呼び出しに失敗したとき
     */
    @Test
    void 想定外の例外はSERVER_ERRORで中身を出さない() throws Exception {
        errorMockMvc.perform(get("/test/unexpected"))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.error.code").value("SERVER_ERROR"))
                .andExpect(jsonPath("$.error.message").value("サーバーでエラーが発生しました"))
                .andExpect(content().string(not(containsString("内部の情報"))));
    }

    /**
     * 存在しないパスは NOT_FOUND。
     *
     * @throws Exception MockMvc の呼び出しに失敗したとき
     */
    @Test
    void 存在しないパスはNOT_FOUND() throws Exception {
        mockMvc.perform(get("/api/v1/not-exists"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error.code").value("NOT_FOUND"));
    }

    /**
     * 使えない HTTP メソッドは 405。コードは仮に BAD_REQUEST。
     * TODO: 405 のコードを api.md 2.4 に足したら、期待するコードを直す
     *
     * @throws Exception MockMvc の呼び出しに失敗したとき
     */
    @Test
    void 使えないHTTPメソッドは405() throws Exception {
        mockMvc.perform(post("/api/v1/admin/periods"))
                .andExpect(status().isMethodNotAllowed())
                .andExpect(jsonPath("$.error.code").value("BAD_REQUEST"));
    }

    /**
     * テスト用のリクエストボディ。
     *
     * @param lastName 姓（必須）
     */
    record TestRequest(@NotBlank(message = "必須です") String lastName) {
    }

    /**
     * 例外を投げるだけのテスト用コントローラー。
     * static でない内部クラスにしているのは、コンポーネントスキャンの対象外にして、
     * ほかのテストのアプリに読み込まれないようにするため（standaloneSetup でだけ使う）。
     */
    @RestController
    class ErrorTestController {

        /**
         * details なしの業務エラーを投げる。
         */
        @GetMapping("/test/api-error")
        void apiError() {
            throw new ApiException(ErrorCode.NOT_FOUND);
        }

        /**
         * details 付きの業務エラーを投げる。
         */
        @GetMapping("/test/api-error-details")
        void apiErrorWithDetails() {
            throw new ApiException(ErrorCode.DUPLICATE, ErrorCode.DUPLICATE.getMessage(), Map.of("existingId", 12));
        }

        /**
         * ボディを入力チェックする。
         *
         * @param request リクエストボディ
         */
        @PostMapping("/test/body")
        void body(@Valid @RequestBody TestRequest request) {
        }

        /**
         * 数値のパス変数を受け取る。
         *
         * @param id ID
         */
        @GetMapping("/test/path/{id}")
        void path(@PathVariable("id") Long id) {
        }

        /**
         * 必須のクエリを受け取る。
         *
         * @param date 日付
         */
        @GetMapping("/test/query")
        void query(@RequestParam("date") LocalDate date) {
        }

        /**
         * 想定外の例外を投げる。
         */
        @GetMapping("/test/unexpected")
        void unexpected() {
            throw new IllegalStateException("内部の情報");
        }
    }
}
