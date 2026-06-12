package com.ssemi.dummygenerator.repository.json;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.ssemi.dummygenerator.exception.FileStorageException;
import com.ssemi.dummygenerator.exception.RepositoryException;
import com.ssemi.dummygenerator.model.Order;
import com.ssemi.dummygenerator.repository.OrderRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Repository;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

@Repository
public class JsonOrderRepository implements OrderRepository {

    private final ObjectMapper objectMapper;
    private final Path filePath;

    public JsonOrderRepository(ObjectMapper objectMapper,
                               @Value("${storage.path.orders}") String filePath) {
        this.objectMapper = objectMapper;
        this.filePath = Paths.get(filePath);
    }

    @Override
    public List<Order> findAll() {
        return readFromFile();
    }

    @Override
    public Order save(Order order) {
        List<Order> existing = readFromFile();
        existing.add(order);
        writeToFile(existing);
        return order;
    }

    @Override
    public List<Order> saveAll(List<Order> orders) {
        List<Order> existing = readFromFile();
        existing.addAll(orders);
        writeToFile(existing);
        return orders;
    }

    @Override
    public void deleteAll() {
        writeToFile(new ArrayList<>());
    }

    @Override
    public List<Order> findBySampleId(String sampleId) {
        return readFromFile().stream()
            .filter(o -> sampleId.equals(o.getSampleId()))
            .collect(Collectors.toList());
    }

    private List<Order> readFromFile() {
        if (!Files.exists(filePath)) {
            return new ArrayList<>();
        }
        try {
            return objectMapper.readValue(filePath.toFile(),
                new TypeReference<List<Order>>() {});
        } catch (IOException e) {
            throw new RepositoryException("주문 파일 읽기 실패: " + filePath, e);
        }
    }

    private void writeToFile(List<Order> orders) {
        Path tempFile = null;
        try {
            tempFile = Files.createTempFile(filePath.getParent(), "orders", ".tmp");
            objectMapper.writeValue(tempFile.toFile(), orders);
            Files.move(tempFile, filePath, StandardCopyOption.REPLACE_EXISTING,
                StandardCopyOption.ATOMIC_MOVE);
        } catch (IOException e) {
            if (tempFile != null) {
                tempFile.toFile().delete();
            }
            throw new FileStorageException("주문 파일 쓰기 실패: " + filePath, filePath, e);
        }
    }
}
