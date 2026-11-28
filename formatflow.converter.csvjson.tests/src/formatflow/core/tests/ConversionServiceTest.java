
package formatflow.core.tests;

import static org.junit.jupiter.api.Assertions.*;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import formatflow.api.FileConverter;
import formatflow.core.ConversionService;
import formatflow.core.ConverterRegistry;

class ConversionServiceTest {

    @TempDir
    Path tempDir;

    private static class TestConverter implements FileConverter {

        private final String sourceFormat;
        private final String targetFormat;

        TestConverter(String sourceFormat, String targetFormat) {
            this.sourceFormat = sourceFormat;
            this.targetFormat = targetFormat;
        }

        @Override
        public String getSourceFormat() {
            return sourceFormat;
        }

        @Override
        public String getTargetFormat() {
            return targetFormat;
        }

        @Override
        public void convert(File source, File target)
                throws IOException {
            Files.copy(
                source.toPath(),
                target.toPath(),
                java.nio.file.StandardCopyOption.REPLACE_EXISTING
            );
        }
    }

    private ConversionService createService(FileConverter... converters) {

        ConverterRegistry registry = new ConverterRegistry(null) {
            @Override
            public List<FileConverter> getConverters() {
                return List.of(converters);
            }
        };

        return new ConversionService(registry);
    }

    @Test
    void shouldConvertUsingDirectPath() throws IOException {

        Path source = tempDir.resolve("input.csv");
        Path target = tempDir.resolve("output.json");

        Files.writeString(source, "test-data");

        ConversionService service = createService(
            new TestConverter("csv", "json")
        );

        service.convert(
            source.toFile(), target.toFile(), "csv", "json"
        );

        assertEquals("test-data", Files.readString(target));
    }

    @Test
    void shouldConvertThroughJson() throws IOException {

        Path source = tempDir.resolve("input.csv");
        Path target = tempDir.resolve("output.yaml");

        Files.writeString(source, "test-data");

        ConversionService service = createService(
            new TestConverter("csv", "json"),
            new TestConverter("json", "yaml")
        );

        service.convert(
            source.toFile(), target.toFile(), "csv", "yaml"
        );

        assertEquals("test-data", Files.readString(target));

        try (var files = Files.list(tempDir)) {
            assertEquals(2, files.count());
        }
    }

    @Test
    void shouldRejectConversionWithoutPath() throws IOException {

        Path source = tempDir.resolve("input.csv");
        Path target = tempDir.resolve("output.xml");

        Files.writeString(source, "test-data");

        ConversionService service = createService(
            new TestConverter("csv", "json")
        );

        IOException exception = assertThrows(
            IOException.class,
            () -> service.convert(
                source.toFile(), target.toFile(), "csv", "xml"
            )
        );

        assertTrue(
            exception.getMessage().contains("No conversion path found")
        );

        assertFalse(Files.exists(target));
    }
    
    @Test
    void shouldPreferDirectConversion() throws IOException {

        Path source = tempDir.resolve("input.csv");
        Path target = tempDir.resolve("output.xml");

        Files.writeString(source, "test-data");

        ConversionService service = createService(
            new TestConverter("csv", "json"),
            new TestConverter("json", "xml"),

            new TestConverter("csv", "xml") {
                @Override
                public void convert(File source, File target)
                        throws IOException {

                    Files.writeString(
                        target.toPath(),
                        "direct-conversion"
                    );
                }
            }
        );

        service.convert(
            source.toFile(), target.toFile(), "csv", "xml"
        );

        assertEquals(
            "direct-conversion",
            Files.readString(target)
        );
    }
}
