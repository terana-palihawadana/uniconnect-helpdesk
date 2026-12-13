package com.uniconnect.helpdesk.config;

import com.sun.net.httpserver.HttpServer;
import com.uniconnect.helpdesk.storage.BucketFileStorage;
import com.uniconnect.helpdesk.storage.FileStorage;
import com.uniconnect.helpdesk.storage.LocalFileStorage;
import com.uniconnect.helpdesk.storage.StorageException;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.mock.web.MockMultipartFile;

import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import static org.junit.jupiter.api.Assertions.*;

// The bucket tests talk to a small stand-in for an S3 server, over real HTTP requests
class StorageConfigTest {

    private static final MockMultipartFile FILE =
            new MockMultipartFile("file", "notes.pdf", "application/pdf", "data".getBytes());

    private final Map<String, byte[]> objects = new ConcurrentHashMap<>();
    private HttpServer server;
    private FileStorage bucket;

    @BeforeEach
    void startServer() throws Exception {
        server = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
        server.createContext("/", exchange -> {
            try (exchange) {
                String path = exchange.getRequestURI().getPath();
                byte[] sent = exchange.getRequestBody().readAllBytes();
                int status = 200;
                byte[] answer = new byte[0];
                if (!String.valueOf(exchange.getRequestHeaders().getFirst("Authorization")).contains("test-key")) {
                    status = 403;
                } else if (exchange.getRequestMethod().equals("PUT")) {
                    objects.put(path, sent);
                } else if (exchange.getRequestMethod().equals("DELETE")) {
                    objects.remove(path);
                    status = 204;
                } else if (objects.containsKey(path)) {
                    answer = objects.get(path);
                } else {
                    status = 404;
                    answer = "<Error><Code>NoSuchKey</Code></Error>".getBytes();
                }
                exchange.sendResponseHeaders(status, answer.length == 0 ? -1 : answer.length);
                exchange.getResponseBody().write(answer);
            }
        });
        server.start();
        bucket = bucketWithKey("test-key");
    }

    @AfterEach
    void stopServer() {
        server.stop(0);
    }

    private FileStorage bucketWithKey(String accessKey) {
        return new StorageConfig().fileStorage("files",
                "http://localhost:" + server.getAddress().getPort(), "auto", accessKey, "secret");
    }

    @Test
    void usesTheUploadsFolderUnlessABucketIsSet() {
        assertInstanceOf(LocalFileStorage.class, new StorageConfig().fileStorage("", "", "auto", "", ""));
        assertInstanceOf(BucketFileStorage.class, bucket);
    }

    @Test
    void bucketSavesOpensAndDeletesFiles() throws Exception {
        bucket.save("replies/notes.pdf", FILE);
        assertArrayEquals("data".getBytes(), objects.get("/files/replies/notes.pdf"));
        assertArrayEquals("data".getBytes(), bucket.load("replies/notes.pdf").orElseThrow().getContentAsByteArray());

        bucket.delete("replies/notes.pdf");
        assertTrue(bucket.load("replies/notes.pdf").isEmpty());
    }

    @Test
    void bucketReportsAProblemInsteadOfLosingTheFileSilently() {
        FileStorage wrongKey = bucketWithKey("wrong");
        assertThrows(StorageException.class, () -> wrongKey.save("notes.pdf", FILE));
        assertThrows(StorageException.class, () -> wrongKey.load("notes.pdf"));
    }

    @Test
    void folderStorageStillOpensFilesSavedWithTheirFolder(@TempDir Path dir) throws Exception {
        FileStorage folder = new LocalFileStorage(dir);
        folder.save("replies/notes.pdf", FILE);
        assertTrue(Files.exists(dir.resolve("replies").resolve("notes.pdf")));
        assertTrue(folder.load("uploads\\replies\\notes.pdf").isPresent());

        folder.delete("uploads/replies/notes.pdf");
        assertTrue(folder.load("replies/notes.pdf").isEmpty());
    }

    @Test
    void folderStorageStaysInsideItsFolder(@TempDir Path dir) {
        assertThrows(IllegalArgumentException.class, () -> new LocalFileStorage(dir).load("../secret.txt"));
    }
}
