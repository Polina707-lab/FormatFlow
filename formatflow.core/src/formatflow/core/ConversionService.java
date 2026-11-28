
package formatflow.core;

import java.io.File;
import java.io.IOException;
import java.util.List;

import formatflow.api.ConverterChangeListener;
import formatflow.api.FileConversionService;
import formatflow.api.FileConverter;
import java.util.ArrayList;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Objects;

import formatflow.api.SafeFileWriter;

public class ConversionService implements FileConversionService {

    private final ConverterRegistry registry;

    public ConversionService(ConverterRegistry registry) {
        this.registry = registry;
    }
    
 // Поиск зарегистрированного конвертера
 // для заданного направления преобразования
 private FileConverter findConverter(
         List<FileConverter> converters,
         String sourceFormat,
         String targetFormat
 ) {
     for (FileConverter converter : converters) {
         if (converter.getSourceFormat().equalsIgnoreCase(sourceFormat)
                 && converter.getTargetFormat().equalsIgnoreCase(targetFormat)) {
             return converter;
         }
     }

     return null;
 }
    
   // Определение последовательности преобразований
private List<FileConverter> findConversionPath(
        String sourceFormat,
        String targetFormat
) {
    // Получаем актуальный список зарегистрированных конвертеров
    List<FileConverter> converters = registry.getConverters();

    // Преобразование в тот же формат не выполняется
    if (sourceFormat.equalsIgnoreCase(targetFormat)) {
        return List.of();
    }

    // Проверяем наличие прямого преобразования
    FileConverter directConverter = findConverter(
            converters,
            sourceFormat,
            targetFormat
    );

    if (directConverter != null) {
        return List.of(directConverter);
    }

    // Проверяем возможность преобразования через JSON
    FileConverter toJson = findConverter(
            converters,
            sourceFormat,
            "JSON"
    );

    FileConverter fromJson = findConverter(
            converters,
            "JSON",
            targetFormat
    );

    // Если оба конвертера доступны, возвращаем их последовательность
    if (toJson != null && fromJson != null) {
        return List.of(toJson, fromJson);
    }

    // Доступная последовательность преобразований отсутствует
    return List.of();
}
    @Override
public void convert(
        File source,
        File target,
        String sourceFormat,
        String targetFormat
) throws IOException {

    // Проверка входных параметров
    if (source == null || target == null) {
        throw new IllegalArgumentException(
                "Source and target files must not be null"
        );
    }

    Objects.requireNonNull(
            sourceFormat, "Source format must not be null"
    );

    Objects.requireNonNull(
            targetFormat, "Target format must not be null"
    );

    // Проверка существования исходного файла
    if (!source.isFile()) {
        throw new IOException(
                "Source file does not exist: " + source
        );
    }

    Path sourcePath = source.toPath().toRealPath();
    Path targetPath = target.toPath()
            .toAbsolutePath().normalize();

    // Запрет перезаписи исходного файла
    if (sourcePath.equals(targetPath)
            || (Files.exists(targetPath)
                && Files.isSameFile(sourcePath, targetPath))) {

        throw new IOException(
                "Source and target must be different files"
        );
    }

    // Определение последовательности преобразований
    List<FileConverter> path =
            findConversionPath(sourceFormat, targetFormat);

    if (path.isEmpty()) {
        throw new IOException(
                "No conversion path found for "
                        + sourceFormat + " -> " + targetFormat
        );
    }

    // Прямое преобразование
    if (path.size() == 1) {
        FileConverter converter = path.get(0);

        SafeFileWriter.write(targetPath, temporaryFile -> {
            converter.convert(source, temporaryFile.toFile());
        });

        return;
    }

    // Преобразование через JSON
    Path intermediateFile = Files.createTempFile(
            targetPath.getParent(),
            ".formatflow-step-",
            ".tmp"
    );

    try {
        // Преобразование исходного файла в JSON
        path.get(0).convert(source, intermediateFile.toFile());

        // Преобразование JSON в целевой формат
        SafeFileWriter.write(targetPath, temporaryFile -> {
            path.get(1).convert(
                    intermediateFile.toFile(),
                    temporaryFile.toFile()
            );
        });

    } finally {
        // Удаление промежуточного файла
        Files.deleteIfExists(intermediateFile);
    }
}
    @Override
    public List<String> getSourceFormats() {

        return registry.getConverters()
                .stream()
                .map(FileConverter::getSourceFormat)
                .distinct()
                .sorted()
                .toList();
    }

    @Override
    public List<String> getTargetFormats(String sourceFormat) {

        if (sourceFormat == null || sourceFormat.isBlank()) {
            return List.of();
        }

        return registry.getConverters()
                .stream()
                .map(FileConverter::getTargetFormat)
                .distinct()
                .filter(targetFormat ->
                        !targetFormat.equalsIgnoreCase(sourceFormat))
                .filter(targetFormat ->
                        !findConversionPath(sourceFormat, targetFormat).isEmpty())
                .sorted()
                .toList();
    }
    
    @Override
    public void addConverterChangeListener(ConverterChangeListener listener) {
        registry.addListener(listener);
    }

    @Override
    public void removeConverterChangeListener(ConverterChangeListener listener) {
        registry.removeListener(listener);
    }
}
