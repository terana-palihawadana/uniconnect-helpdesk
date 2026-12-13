package com.uniconnect.helpdesk.storage;

import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Optional;

// Keeps files in a folder on this computer; used for development
public class LocalFileStorage implements FileStorage {

    private final Path folder;

    public LocalFileStorage(Path folder) {
        this.folder = folder.toAbsolutePath().normalize();
    }

    @Override
    public void save(String name, MultipartFile file) {
        Path path = resolve(name);
        try (InputStream in = file.getInputStream()) {
            Files.createDirectories(path.getParent());
            Files.copy(in, path);
        } catch (IOException e) {
            throw new StorageException("The file could not be saved. Please try again.", e);
        }
    }

    @Override
    public Optional<Resource> load(String name) {
        Path path = resolve(name);
        return Files.isReadable(path) ? Optional.of(new FileSystemResource(path)) : Optional.empty();
    }

    @Override
    public void delete(String name) {
        try {
            Files.deleteIfExists(resolve(name));
        } catch (IOException e) {
            throw new StorageException("The file could not be deleted.", e);
        }
    }

    private Path resolve(String name) {
        Path path = folder.resolve(FileStorage.cleanName(name)).normalize();
        if (!path.startsWith(folder)) {
            throw new IllegalArgumentException("Invalid file name");
        }
        return path;
    }
}
