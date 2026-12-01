package com.quan.scanova.period;

import com.quan.scanova.TestcontainersConfiguration;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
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

    @Autowired
    private MockMvc mockMvc;

    /**
     * 時限は5つで、時限番号の順に返る（BR-086）。
     *
     * @throws Exception MockMvc の呼び出しに失敗したとき
     */
    @Test
    void 時限は5つを時限番号の順で返す() throws Exception {
        mockMvc.perform(get("/api/v1/admin/periods"))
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
        mockMvc.perform(get("/api/v1/admin/periods"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].startTime").value("09:15:00"))
                .andExpect(jsonPath("$[0].endTime").value("10:45:00"))
                .andExpect(jsonPath("$[4].startTime").value("17:00:00"))
                .andExpect(jsonPath("$[4].endTime").value("18:30:00"));
    }
}
