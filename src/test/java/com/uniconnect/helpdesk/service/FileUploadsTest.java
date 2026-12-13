package com.uniconnect.helpdesk.service;

import com.uniconnect.helpdesk.storage.LocalFileStorage;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.mock.web.MockMultipartFile;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class FileUploadsTest {

    @TempDir Path dir;

    private static MockMultipartFile file(String name, int size) {
        return new MockMultipartFile("files", name, "image/png", new byte[size]);
    }

    @ParameterizedTest
    @ValueSource(strings = {"photo.jpg", "PHOTO.JPG", "scan.pdf", "essay.docx"})
    void acceptsImagesPdfsAndWordDocuments(String name) {
        assertDoesNotThrow(() -> FileUploads.validate(file(name, 10)));
    }

    // Every file here claims to be image/png
    @ParameterizedTest
    @ValueSource(strings = {"page.html", "image.svg", "virus.exe", "photo.jpg.html", "noextension", ""})
    void rejectsOtherFilesEvenIfTheyClaimToBeImages(String name) {
        assertThrows(IllegalArgumentException.class, () -> FileUploads.validate(file(name, 10)));
    }

    @Test
    void enforcesTheSizeLimit() {
        int limit = 5 * 1024 * 1024;
        assertDoesNotThrow(() -> FileUploads.validate(file("a.png", limit)));
        assertThrows(IllegalArgumentException.class, () -> FileUploads.validate(file("a.png", limit + 1)));
    }

    @Test
    void filesWithTheSameNameDoNotOverwriteEachOther() throws Exception {
        LocalFileStorage storage = new LocalFileStorage(dir);
        String first = FileUploads.store(file("a.png", 1), storage, "reply_");
        String second = FileUploads.store(file("a.png", 2), storage, "reply_");
        assertNotEquals(first, second);
        assertEquals(1, Files.size(dir.resolve(first)));
        assertEquals(2, Files.size(dir.resolve(second)));
    }
}
