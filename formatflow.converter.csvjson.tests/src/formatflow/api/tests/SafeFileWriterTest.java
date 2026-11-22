
package formatflow.api.tests;

import static org.junit.jupiter.api.Assertions.*;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import formatflow.api.SafeFileWriter;

class SafeFileWriterTest {

    @Test
    void shouldPreserveExistingFileWhenWritingFails(
            @TempDir Path tempDir) throws IOException {

        Path target = tempDir.resolve("result.json");

        // Создаём существующий файл
        Files.writeString(target, "Original content");

        // Имитируем ошибку во время записи
        IOException exception = assertThrows(
                IOException.class,
                () -> SafeFileWriter.write(target, tempFile -> {

                    Files.writeString(tempFile, "Incomplete content");

                    throw new IOException("Conversion failed");
                })
        );

        // Проверяем, что ошибка передана вызывающему коду
        assertEquals("Conversion failed", exception.getMessage());

        // Проверяем, что исходный файл не изменился
        assertEquals("Original content", Files.readString(target));

        // Проверяем, что временный файл удалён
        try (var files = Files.list(tempDir)) {
            assertEquals(1, files.count());
        }
    }
}
