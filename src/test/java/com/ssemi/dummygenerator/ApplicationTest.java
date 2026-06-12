package com.ssemi.dummygenerator;

import com.ssemi.dummygenerator.generator.GeneratorConfig;
import com.ssemi.dummygenerator.service.DummyDataService;
import com.ssemi.dummygenerator.service.GenerationResult;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("Application CLI 파싱 및 실행 테스트")
class ApplicationTest {

    @Mock
    DummyDataService dummyDataService;

    Application application;

    @BeforeEach
    void setUp() {
        application = new Application(dummyDataService);
    }

    @AfterEach
    void tearDown() throws IOException {
        Files.writeString(Paths.get("data/samples.json"), "[]");
        Files.writeString(Paths.get("data/orders.json"), "[]");
    }

    // ── parseArgs 테스트 ──────────────────────────────────────────────

    @Test
    @DisplayName("--samples와 --orders 인자를 파싱한다")
    void parseArgs_samples와_orders를_파싱한다() {
        GeneratorConfig config = application.parseArgs(new String[]{"--samples", "5", "--orders", "20"});

        assertThat(config.getSampleCount()).isEqualTo(5);
        assertThat(config.getOrderCount()).isEqualTo(20);
        assertThat(config.isReset()).isFalse();
    }

    @Test
    @DisplayName("--reset 플래그를 파싱한다")
    void parseArgs_reset_플래그를_파싱한다() {
        GeneratorConfig config = application.parseArgs(new String[]{"--reset"});

        assertThat(config.isReset()).isTrue();
    }

    @Test
    @DisplayName("인자 없이 실행 시 기본값(10, 50, false)을 사용한다")
    void parseArgs_인자_없을때_기본값을_사용한다() {
        GeneratorConfig config = application.parseArgs(new String[]{});

        assertThat(config.getSampleCount()).isEqualTo(10);
        assertThat(config.getOrderCount()).isEqualTo(50);
        assertThat(config.isReset()).isFalse();
    }

    @Test
    @DisplayName("모든 인자를 함께 파싱한다")
    void parseArgs_모든_인자를_함께_파싱한다() {
        GeneratorConfig config = application.parseArgs(
            new String[]{"--samples", "3", "--orders", "15", "--reset"});

        assertThat(config.getSampleCount()).isEqualTo(3);
        assertThat(config.getOrderCount()).isEqualTo(15);
        assertThat(config.isReset()).isTrue();
    }

    // ── confirmReset 테스트 ───────────────────────────────────────────

    @Test
    @DisplayName("confirmReset에서 Y 입력 시 true를 반환한다")
    void confirmReset_Y_입력시_true를_반환한다() {
        application.setInputStream(new ByteArrayInputStream("Y\n".getBytes()));

        assertThat(application.confirmReset()).isTrue();
    }

    @Test
    @DisplayName("confirmReset에서 y 소문자 입력 시 true를 반환한다")
    void confirmReset_y_소문자_입력시_true를_반환한다() {
        application.setInputStream(new ByteArrayInputStream("y\n".getBytes()));

        assertThat(application.confirmReset()).isTrue();
    }

    @Test
    @DisplayName("confirmReset에서 N 입력 시 false를 반환한다")
    void confirmReset_N_입력시_false를_반환한다() {
        application.setInputStream(new ByteArrayInputStream("N\n".getBytes()));

        assertThat(application.confirmReset()).isFalse();
    }

    @Test
    @DisplayName("confirmReset에서 기타 입력 시 false를 반환한다")
    void confirmReset_기타_입력시_false를_반환한다() {
        application.setInputStream(new ByteArrayInputStream("no\n".getBytes()));

        assertThat(application.confirmReset()).isFalse();
    }

    // ── run 테스트 ────────────────────────────────────────────────────

    @Test
    @DisplayName("reset 없이 run 실행 시 DummyDataService.execute를 호출한다")
    void run_reset_없이_서비스를_호출한다() throws Exception {
        GenerationResult result = new GenerationResult(5, 10, false, LocalDateTime.now());
        when(dummyDataService.execute(any())).thenReturn(result);

        application.run("--samples", "5", "--orders", "10");

        verify(dummyDataService).execute(any(GeneratorConfig.class));
    }

    @Test
    @DisplayName("reset 후 Y 확인 시 DummyDataService.execute를 호출한다")
    void run_reset_Y_확인시_서비스를_호출한다() throws Exception {
        application.setInputStream(new ByteArrayInputStream("Y\n".getBytes()));
        GenerationResult result = new GenerationResult(5, 10, true, LocalDateTime.now());
        when(dummyDataService.execute(any())).thenReturn(result);

        application.run("--samples", "5", "--orders", "10", "--reset");

        verify(dummyDataService).execute(any(GeneratorConfig.class));
    }

    @Test
    @DisplayName("reset 후 N 확인 시 DummyDataService.execute를 호출하지 않는다")
    void run_reset_N_확인시_서비스를_호출하지_않는다() throws Exception {
        application.setInputStream(new ByteArrayInputStream("N\n".getBytes()));

        application.run("--samples", "5", "--orders", "10", "--reset");

        verify(dummyDataService, never()).execute(any());
    }

    // ── main 통합 테스트 ──────────────────────────────────────────────

    @Test
    @DisplayName("main 메서드가 정상 실행된다 (통합 테스트)")
    void main_메서드가_정상_실행된다() {
        assertThatCode(() -> Application.main(new String[]{"--samples", "1", "--orders", "2"}))
            .doesNotThrowAnyException();
    }
}
