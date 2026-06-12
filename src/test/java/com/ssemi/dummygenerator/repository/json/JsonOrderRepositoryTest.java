package com.ssemi.dummygenerator.repository.json;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.ssemi.dummygenerator.exception.FileStorageException;
import com.ssemi.dummygenerator.exception.RepositoryException;
import com.ssemi.dummygenerator.model.Order;
import com.ssemi.dummygenerator.model.enums.OrderStatus;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.assertj.core.api.Assertions.*;

@DisplayName("JsonOrderRepository 파일 I/O 테스트")
class JsonOrderRepositoryTest {

    @TempDir
    Path tempDir;

    ObjectMapper objectMapper;
    JsonOrderRepository repository;

    @BeforeEach
    void setUp() throws IOException {
        objectMapper = new ObjectMapper();
        objectMapper.disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);
        Path orderFile = tempDir.resolve("orders.json");
        Files.writeString(orderFile, "[]");
        repository = new JsonOrderRepository(objectMapper, orderFile.toString());
    }

    @Test
    @DisplayName("파일이 없으면 빈 리스트를 반환한다")
    void 파일이_없으면_빈_리스트를_반환한다() {
        JsonOrderRepository emptyRepo = new JsonOrderRepository(objectMapper,
            tempDir.resolve("nonexistent.json").toString());

        List<Order> result = emptyRepo.findAll();

        assertThat(result).isEmpty();
    }

    @Test
    @DisplayName("빈 파일이면 빈 리스트를 반환한다")
    void 빈_파일이면_빈_리스트를_반환한다() {
        List<Order> result = repository.findAll();
        assertThat(result).isEmpty();
    }

    @Test
    @DisplayName("save 후 findAll에서 저장된 주문을 조회할 수 있다")
    void save_후_조회할_수_있다() {
        Order order = new Order("ORD-20260612-0001", "S-001", "삼성전자 파운드리", 250, OrderStatus.RELEASE);

        repository.save(order);
        List<Order> result = repository.findAll();

        assertThat(result).hasSize(1);
        assertThat(result.get(0).getOrderId()).isEqualTo("ORD-20260612-0001");
    }

    @Test
    @DisplayName("saveAll로 여러 주문을 한 번에 저장한다")
    void saveAll로_여러_주문을_저장한다() {
        List<Order> orders = List.of(
            new Order("ORD-20260612-0001", "S-001", "삼성전자 파운드리", 250, OrderStatus.RELEASE),
            new Order("ORD-20260612-0002", "S-002", "SK하이닉스", 100, OrderStatus.CONFIRMED),
            new Order("ORD-20260612-0003", "S-001", "LG이노텍", 50, OrderStatus.RESERVED)
        );

        List<Order> saved = repository.saveAll(orders);
        List<Order> result = repository.findAll();

        assertThat(saved).hasSize(3);
        assertThat(result).hasSize(3);
        assertThat(result).extracting(Order::getOrderId)
            .containsExactlyInAnyOrder(
                "ORD-20260612-0001", "ORD-20260612-0002", "ORD-20260612-0003"
            );
    }

    @Test
    @DisplayName("deleteAll 후 findAll은 빈 리스트를 반환한다")
    void deleteAll_후_빈_리스트를_반환한다() {
        repository.save(new Order("ORD-20260612-0001", "S-001", "삼성전자 파운드리", 250, OrderStatus.RELEASE));
        repository.deleteAll();

        List<Order> result = repository.findAll();

        assertThat(result).isEmpty();
    }

    @Test
    @DisplayName("findBySampleId로 특정 sampleId에 연결된 주문 목록을 반환한다")
    void findBySampleId로_주문_목록을_반환한다() {
        repository.save(new Order("ORD-20260612-0001", "S-001", "삼성전자", 250, OrderStatus.RELEASE));
        repository.save(new Order("ORD-20260612-0002", "S-002", "SK하이닉스", 100, OrderStatus.CONFIRMED));
        repository.save(new Order("ORD-20260612-0003", "S-001", "LG이노텍", 50, OrderStatus.RESERVED));

        List<Order> result = repository.findBySampleId("S-001");

        assertThat(result).hasSize(2);
        assertThat(result).extracting(Order::getOrderId)
            .containsExactlyInAnyOrder("ORD-20260612-0001", "ORD-20260612-0003");
    }

    @Test
    @DisplayName("findBySampleId로 없는 sampleId 조회시 빈 리스트를 반환한다")
    void findBySampleId로_없는_sampleId_조회시_빈_리스트를_반환한다() {
        List<Order> result = repository.findBySampleId("S-999");
        assertThat(result).isEmpty();
    }

    @Test
    @DisplayName("손상된 JSON 파일 읽기 시 RepositoryException을 던진다")
    void 손상된_JSON_파일이면_RepositoryException을_던진다() throws IOException {
        Path corruptedFile = tempDir.resolve("corrupted.json");
        Files.writeString(corruptedFile, "not valid json {{{");
        JsonOrderRepository corruptedRepo = new JsonOrderRepository(objectMapper, corruptedFile.toString());

        assertThatThrownBy(corruptedRepo::findAll)
            .isInstanceOf(RepositoryException.class);
    }

    @Test
    @DisplayName("쓰기 불가능한 경로에 저장 시 FileStorageException을 던진다")
    void 쓰기_불가능한_경로에_저장시_FileStorageException을_던진다() {
        JsonOrderRepository invalidRepo = new JsonOrderRepository(objectMapper,
            "/nonexistent_root_dir/orders.json");
        Order order = new Order("ORD-1", "S-001", "테스트", 10, OrderStatus.RELEASE);

        assertThatThrownBy(() -> invalidRepo.save(order))
            .isInstanceOf(FileStorageException.class);
    }

    @Test
    @DisplayName("saveAll에 쓰기 불가능한 경로이면 FileStorageException을 던진다")
    void saveAll_쓰기_불가능한_경로이면_FileStorageException을_던진다() {
        JsonOrderRepository invalidRepo = new JsonOrderRepository(objectMapper,
            "/nonexistent_root_dir/orders.json");
        List<Order> orders = List.of(new Order("ORD-1", "S-001", "테스트", 10, OrderStatus.RELEASE));

        assertThatThrownBy(() -> invalidRepo.saveAll(orders))
            .isInstanceOf(FileStorageException.class);
    }

    @Test
    @DisplayName("임시파일 생성 후 이동 실패 시 임시파일 삭제 후 FileStorageException을 던진다")
    void 임시파일_생성_후_이동_실패시_FileStorageException을_던진다() throws IOException {
        // 대상 경로를 디렉토리로 만들면 createTempFile 성공 후 Files.move가 실패한다
        // deleteAll은 readFromFile 없이 바로 writeToFile을 호출하므로 tempFile != null 경로를 커버한다
        Path targetAsDir = tempDir.resolve("target-as-dir.json");
        Files.createDirectory(targetAsDir);
        JsonOrderRepository repo = new JsonOrderRepository(objectMapper, targetAsDir.toString());

        assertThatThrownBy(repo::deleteAll)
            .isInstanceOf(FileStorageException.class);
    }
}
