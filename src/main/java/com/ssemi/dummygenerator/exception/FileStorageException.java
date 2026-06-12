package com.ssemi.dummygenerator.exception;

import java.nio.file.Path;

public class FileStorageException extends RepositoryException {

    private final Path targetFile;

    public FileStorageException(String message, Path targetFile, Throwable cause) {
        super(message, cause);
        this.targetFile = targetFile;
    }

    public Path getTargetFile() {
        return targetFile;
    }
}
