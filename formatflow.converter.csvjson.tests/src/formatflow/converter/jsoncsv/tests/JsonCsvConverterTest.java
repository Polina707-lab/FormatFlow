
package formatflow.converter.jsoncsv.tests;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import formatflow.converter.jsoncsv.JsonCsvConverter;

class JsonCsvConverterTest {

    @Test
    void shouldConvertNestedJsonToCsv(@TempDir Path tempDir)
            throws IOException {

        Path source = tempDir.resolve("students.json");
        Path target = tempDir.resolve("students.csv");

        String json = """
                [
                  {
                    "id": 1,
                    "name": "Anna",
                    "address": {
                      "city": "Minsk"
                    }
                  },
                  {
                    "id": 2,
                    "name": "Max, Jr.",
                    "address": {
                      "city": "Brest"
                    },
                    "active": true
                  }
                ]
                """;

        Files.writeString(source, json);

        JsonCsvConverter converter = new JsonCsvConverter();
        converter.convert(source.toFile(), target.toFile());

        String actualCsv = Files.readString(target);

        String expectedCsv = String.join(
                System.lineSeparator(),
                "id,name,address.city,active",
                "1,Anna,Minsk,",
                "2,\"Max, Jr.\",Brest,true",
                ""
        );

        assertEquals(expectedCsv, actualCsv);
    }
}
