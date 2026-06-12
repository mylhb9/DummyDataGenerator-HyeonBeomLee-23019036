package com.ssemi.dummygenerator.repository;

import com.ssemi.dummygenerator.model.Sample;

import java.util.List;
import java.util.Optional;

public interface SampleRepository {
    List<Sample> findAll();
    Sample save(Sample sample);
    List<Sample> saveAll(List<Sample> samples);
    void deleteAll();
    Optional<Sample> findById(String sampleId);
}
