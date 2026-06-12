package com.ssemi.dummygenerator.repository.json;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.ssemi.dummygenerator.exception.FileStorageException;
import com.ssemi.dummygenerator.exception.RepositoryException;
import com.ssemi.dummygenerator.model.Sample;
import com.ssemi.dummygenerator.repository.SampleRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Repository;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@Repository
public class JsonSampleRepository implements SampleRepository {

    private final ObjectMapper objectMapper;
    private final Path filePath;

    public JsonSampleRepository(ObjectMapper objectMapper,
                                @Value("${storage.path.samples}") String filePath) {
        this.objectMapper = objectMapper;
        this.filePath = Paths.get(filePath);
    }

    @Override
    public List<Sample> findAll() {
        return readFromFile();
    }

    @Override
    public Sample save(Sample sample) {
        List<Sample> existing = readFromFile();
        existing.add(sample);
        writeToFile(existing);
        return sample;
    }

    @Override
    public List<Sample> saveAll(List<Sample> samples) {
        List<Sample> existing = readFromFile();
        existing.addAll(samples);
        writeToFile(existing);
        return samples;
    }

    @Override
    public void deleteAll() {
        writeToFile(new ArrayList<>());
    }

    @Override
    public Optional<Sample> findById(String sampleId) {
        return readFromFile().stream()
            .filter(s -> sampleId.equals(s.getSampleId()))
            .findFirst();
    }

    private List<Sample> readFromFile() {
        if (!Files.exists(filePath)) {
            return new ArrayList<>();
        }
        try {
            return objectMapper.readValue(filePath.toFile(),
                new TypeReference<List<Sample>>() {});
        } catch (IOException e) {
            throw new RepositoryException("시료 파일 읽기 실패: " + filePath, e);
        }
    }

    private void writeToFile(List<Sample> samples) {
        Path tempFile = null;
        try {
            tempFile = Files.createTempFile(filePath.getParent(), "samples", ".tmp");
            objectMapper.writeValue(tempFile.toFile(), samples);
            Files.move(tempFile, filePath, StandardCopyOption.REPLACE_EXISTING,
                StandardCopyOption.ATOMIC_MOVE);
        } catch (IOException e) {
            if (tempFile != null) {
                tempFile.toFile().delete();
            }
            throw new FileStorageException("시료 파일 쓰기 실패: " + filePath, filePath, e);
        }
    }
}
