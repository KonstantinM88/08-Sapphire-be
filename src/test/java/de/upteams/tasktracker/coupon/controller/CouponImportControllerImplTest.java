package de.upteams.tasktracker.coupon.controller;

import de.upteams.tasktracker.coupon.service.importing.CouponExcelImporter;
import de.upteams.tasktracker.security.filter.JwtTokenFilter;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentMatchers;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.io.InputStream;

import static org.mockito.BDDMockito.given;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(controllers = CouponImportControllerImpl.class)
@AutoConfigureMockMvc(addFilters = false)
@TestPropertySource(properties = {
        "server.error.include-message=always",
        "server.error.include-binding-errors=never"
})
class CouponImportControllerImplTest {

    @Autowired
    MockMvc mvc;

    @MockitoBean
    CouponExcelImporter reader;

    @MockitoBean
    JwtTokenFilter jwtTokenFilter;

    @Test
    @DisplayName("Rejects non-xlsx extension with default error format")
    void rejectsNonXlsx() throws Exception {
        var file = new MockMultipartFile("file", "coupons.csv", "text/csv", "code;state".getBytes());

        mvc.perform(multipart("/api/v1/coupon/import").file(file))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.error").value("Bad Request"))
                .andExpect(jsonPath("$.message").value("Only .xlsx files are accepted"))
                .andExpect(jsonPath("$.path").value("/api/v1/coupon/import"))
                .andExpect(jsonPath("$.timestamp").exists());
    }

    @Test
    @DisplayName("Rejects empty file (400)")
    void rejectsEmptyFile() throws Exception {
        var file = new MockMultipartFile("file", "coupons.xlsx",
                "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet", new byte[0]);

        mvc.perform(multipart("/api/v1/coupon/import").file(file))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.message").value("File is empty"))
                .andExpect(jsonPath("$.path").value("/api/v1/coupon/import"))
                .andExpect(jsonPath("$.timestamp").exists());
    }

    @DisplayName("Reader failure becomes 400 with generic message")
    void readerFailure() throws Exception {
        var file = new MockMultipartFile("file", "coupons.xlsx",
                "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet", new byte[]{1});

        given(reader.read(ArgumentMatchers.any(InputStream.class), ArgumentMatchers.eq("coupons.xlsx")))
                .willThrow(new RuntimeException("boom"));

        mvc.perform(multipart("/api/v1/coupon/import").file(file))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Failed to read Excel file"));
    }

    @Test
    @DisplayName("Rejects file with correct contentType but wrong extension")
    void wrongExtensionEvenWithGoodContentType() throws Exception {
        var file = new MockMultipartFile(
                "file", "coupons.csv",
                "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
                "code;state".getBytes()
        );

        mvc.perform(multipart("/api/v1/coupon/import").file(file))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Only .xlsx files are accepted"));
    }
}


