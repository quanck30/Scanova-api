package com.quan.scanova.period;

import com.quan.scanova.TestcontainersConfiguration;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/*
      ファイル名：PeriodControllerTest
      作成日：2026/11/27
      作成者：ディンビンクアン
 */
// H-29 時限の一覧（api.md 12.7、BR-086）
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class PeriodControllerTest {

    private static final String ADMIN_LOGIN_ID = "TA901";
    private static final String ADMIN_PASSWORD = "periodTest1";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    /** A-01 でログインした管理者の Cookie（SCANOVA_SESSION） */
    private Cookie sessionCookie;

    /**
     * テスト用の管理者を用意し（なければ作る）、A-01 で Web からログインして Cookie を受け取る。
     *
     * @throws Exception MockMvc の呼び出しに失敗したとき
     */
    @BeforeEach
    void loginAsAdmin() throws Exception {
        String hash = new BCryptPasswordEncoder().encode(ADMIN_PASSWORD);
        jdbcTemplate.update("""
                INSERT INTO accounts (login_id, password_hash, role, must_change_password)
                VALUES (?, ?, 'ADMIN', FALSE)
                ON CONFLICT (login_id) DO UPDATE
                    SET password_hash = EXCLUDED.password_hash, failed_login_count = 0, locked_until = NULL
                """, ADMIN_LOGIN_ID, hash);
        jdbcTemplate.update("""
                INSERT INTO admins (account_id, last_name, first_name, last_name_kana, first_name_kana)
                SELECT account_id, '時限', '太郎', 'ジゲン', 'タロウ' FROM accounts WHERE login_id = ?
                ON CONFLICT (account_id) DO NOTHING
                """, ADMIN_LOGIN_ID);

        sessionCookie = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"loginId":"%s","password":"%s","client":"WEB"}
                                """.formatted(ADMIN_LOGIN_ID, ADMIN_PASSWORD)))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getCookie("SCANOVA_SESSION");
    }

    /**
     * 時限は5つで、時限番号の順に返る（BR-086）。
     *
     * @throws Exception MockMvc の呼び出しに失敗したとき
     */
    @Test
    void 時限は5つを時限番号の順で返す() throws Exception {
        mockMvc.perform(get("/api/v1/admin/periods").cookie(sessionCookie))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(5))
                .andExpect(jsonPath("$[0].periodNo").value(1))
                .andExpect(jsonPath("$[1].periodNo").value(2))
                .andExpect(jsonPath("$[2].periodNo").value(3))
                .andExpect(jsonPath("$[3].periodNo").value(4))
                .andExpect(jsonPath("$[4].periodNo").value(5));
    }

    /**
     * 開始・終了の時刻が初期データ（V2）のとおりに返る（BR-086）。
     *
     * @throws Exception MockMvc の呼び出しに失敗したとき
     */
    @Test
    void 時限の開始と終了の時刻は初期データのとおり() throws Exception {
        mockMvc.perform(get("/api/v1/admin/periods").cookie(sessionCookie))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].startTime").value("09:15:00"))
                .andExpect(jsonPath("$[0].endTime").value("10:45:00"))
                .andExpect(jsonPath("$[4].startTime").value("17:00:00"))
                .andExpect(jsonPath("$[4].endTime").value("18:30:00"));
    }

    /**
     * ログインしていなければ SESSION_INVALID（api.md 2.4）。
     *
     * @throws Exception MockMvc の呼び出しに失敗したとき
     */
    @Test
    void ログインしていなければSESSION_INVALID() throws Exception {
        mockMvc.perform(get("/api/v1/admin/periods"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error.code").value("SESSION_INVALID"));
    }
}
