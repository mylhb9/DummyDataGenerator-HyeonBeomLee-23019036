package com.ssemi.dummygenerator.exception;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Path;
import java.nio.file.Paths;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("예외 클래스 테스트")
class ExceptionTest {

    @Test
    @DisplayName("DataGenerationException을 메시지로 생성한다")
    void DataGenerationException_메시지로_생성된다() {
        DataGenerationException ex = new DataGenerationException("생성 오류");
        assertThat(ex.getMessage()).isEqualTo("생성 오류");
        assertThat(ex).isInstanceOf(RuntimeException.class);
    }

    @Test
    @DisplayName("DataGenerationException을 메시지와 원인 예외로 생성한다")
    void DataGenerationException_원인_예외와_함께_생성된다() {
        Throwable cause = new RuntimeException("root cause");
        DataGenerationException ex = new DataGenerationException("생성 오류", cause);
        assertThat(ex.getMessage()).isEqualTo("생성 오류");
        assertThat(ex.getCause()).isEqualTo(cause);
    }

    @Test
    @DisplayName("RepositoryException을 메시지로 생성한다")
    void RepositoryException_메시지로_생성된다() {
        RepositoryException ex = new RepositoryException("저장소 오류");
        assertThat(ex.getMessage()).isEqualTo("저장소 오류");
        assertThat(ex).isInstanceOf(RuntimeException.class);
    }

    @Test
    @DisplayName("RepositoryException을 메시지와 원인 예외로 생성한다")
    void RepositoryException_원인_예외와_함께_생성된다() {
        Throwable cause = new IOException("io error");
        RepositoryException ex = new RepositoryException("저장소 오류", cause);
        assertThat(ex.getMessage()).isEqualTo("저장소 오류");
        assertThat(ex.getCause()).isEqualTo(cause);
    }

    @Test
    @DisplayName("FileStorageException을 메시지, 경로, 원인 예외로 생성한다")
    void FileStorageException_경로와_원인_예외로_생성된다() {
        Path path = Paths.get("/data/samples.json");
        IOException cause = new IOException("파일 쓰기 실패");
        FileStorageException ex = new FileStorageException("파일 저장 오류", path, cause);

        assertThat(ex.getMessage()).isEqualTo("파일 저장 오류");
        assertThat(ex.getTargetFile()).isEqualTo(path);
        assertThat(ex.getCause()).isEqualTo(cause);
        assertThat(ex).isInstanceOf(RepositoryException.class);
    }
}
