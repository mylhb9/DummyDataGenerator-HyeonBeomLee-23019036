package com.ssemi.dummygenerator.repository.json;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.ssemi.dummygenerator.exception.FileStorageException;
import com.ssemi.dummygenerator.exception.RepositoryException;
import com.ssemi.dummygenerator.model.Sample;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.*;

@DisplayName("JsonSampleRepository 파일 I/O 테스트")
class JsonSampleRepositoryTest {

    @TempDir
    Path tempDir;

    ObjectMapper objectMapper;
    JsonSampleRepository repository;
    Path sampleFile;

    @BeforeEach
    void setUp() throws IOException {
        objectMapper = new ObjectMapper();
        objectMapper.disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);
        sampleFile = tempDir.resolve("samples.json");
        Files.writeString(sampleFile, "[]");
        repository = new JsonSampleRepository(objectMapper, sampleFile.toString());
    }

    @Test
    @DisplayName("파일이 없으면 빈 리스트를 반환한다")
    void 파일이_없으면_빈_리스트를_반환한다() {
        JsonSampleRepository emptyRepo = new JsonSampleRepository(objectMapper,
            tempDir.resolve("nonexistent.json").toString());

        List<Sample> result = emptyRepo.findAll();

        assertThat(result).isEmpty();
    }

    @Test
    @DisplayName("빈 파일이면 빈 리스트를 반환한다")
    void 빈_파일이면_빈_리스트를_반환한다() {
        List<Sample> result = repository.findAll();
        assertThat(result).isEmpty();
    }

    @Test
    @DisplayName("save 후 findAll에서 저장된 시료를 조회할 수 있다")
    void save_후_조회할_수_있다() {
        Sample sample = new Sample("S-001", "실리콘 웨이퍼", 0.5, 0.92, 350);

        repository.save(sample);
        List<Sample> result = repository.findAll();

        assertThat(result).hasSize(1);
        assertThat(result.get(0).getSampleId()).isEqualTo("S-001");
    }

    @Test
    @DisplayName("saveAll로 여러 시료를 한 번에 저장한다")
    void saveAll로_여러_시료를_저장한다() {
        List<Sample> samples = List.of(
            new Sample("S-001", "실리콘 웨이퍼", 0.5, 0.92, 350),
            new Sample("S-002", "GaN 에피택셀", 0.3, 0.78, 120),
            new Sample("S-003", "SiC 파워기판", 0.8, 0.85, 200)
        );

        List<Sample> saved = repository.saveAll(samples);
        List<Sample> result = repository.findAll();

        assertThat(saved).hasSize(3);
        assertThat(result).hasSize(3);
        assertThat(result).extracting(Sample::getSampleId)
            .containsExactlyInAnyOrder("S-001", "S-002", "S-003");
    }

    @Test
    @DisplayName("deleteAll 후 findAll은 빈 리스트를 반환한다")
    void deleteAll_후_빈_리스트를_반환한다() {
        repository.save(new Sample("S-001", "실리콘 웨이퍼", 0.5, 0.92, 350));
        repository.deleteAll();

        List<Sample> result = repository.findAll();

        assertThat(result).isEmpty();
    }

    @Test
    @DisplayName("findById로 존재하는 시료를 조회한다")
    void findById로_존재하는_시료를_조회한다() {
        repository.save(new Sample("S-001", "실리콘 웨이퍼", 0.5, 0.92, 350));

        Optional<Sample> result = repository.findById("S-001");

        assertThat(result).isPresent();
        assertThat(result.get().getSampleId()).isEqualTo("S-001");
    }

    @Test
    @DisplayName("findById로 없는 sampleId 조회시 빈 Optional을 반환한다")
    void findById로_없는_시료는_빈_Optional을_반환한다() {
        Optional<Sample> result = repository.findById("S-999");
        assertThat(result).isEmpty();
    }

    @Test
    @DisplayName("손상된 JSON 파일 읽기 시 RepositoryException을 던진다")
    void 손상된_JSON_파일이면_RepositoryException을_던진다() throws IOException {
        Path corruptedFile = tempDir.resolve("corrupted.json");
        Files.writeString(corruptedFile, "this is not valid json {{{");
        JsonSampleRepository corruptedRepo = new JsonSampleRepository(objectMapper, corruptedFile.toString());

        assertThatThrownBy(corruptedRepo::findAll)
            .isInstanceOf(RepositoryException.class);
    }

    @Test
    @DisplayName("쓰기 불가능한 경로에 저장 시 FileStorageException을 던진다")
    void 쓰기_불가능한_경로에_저장시_FileStorageException을_던진다() {
        JsonSampleRepository invalidRepo = new JsonSampleRepository(objectMapper,
            "/nonexistent_root_dir/samples.json");
        Sample sample = new Sample("S-001", "테스트", 0.5, 0.9, 100);

        assertThatThrownBy(() -> invalidRepo.save(sample))
            .isInstanceOf(FileStorageException.class);
    }

    @Test
    @DisplayName("saveAll에 쓰기 불가능한 경로이면 FileStorageException을 던진다")
    void saveAll_쓰기_불가능한_경로이면_FileStorageException을_던진다() {
        JsonSampleRepository invalidRepo = new JsonSampleRepository(objectMapper,
            "/nonexistent_root_dir/samples.json");
        List<Sample> samples = List.of(new Sample("S-001", "테스트", 0.5, 0.9, 100));

        assertThatThrownBy(() -> invalidRepo.saveAll(samples))
            .isInstanceOf(FileStorageException.class);
    }

    @Test
    @DisplayName("임시파일 생성 후 이동 실패 시 임시파일 삭제 후 FileStorageException을 던진다")
    void 임시파일_생성_후_이동_실패시_FileStorageException을_던진다() throws IOException {
        // 대상 경로를 디렉토리로 만들면 createTempFile 성공 후 Files.move가 실패한다
        // deleteAll은 readFromFile 없이 바로 writeToFile을 호출하므로 tempFile != null 경로를 커버한다
        Path targetAsDir = tempDir.resolve("target-as-dir.json");
        Files.createDirectory(targetAsDir);
        JsonSampleRepository repo = new JsonSampleRepository(objectMapper, targetAsDir.toString());

        assertThatThrownBy(repo::deleteAll)
            .isInstanceOf(FileStorageException.class);
    }
}
