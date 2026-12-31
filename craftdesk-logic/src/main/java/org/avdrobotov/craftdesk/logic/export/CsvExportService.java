package org.avdrobotov.craftdesk.logic.export;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.function.Function;

/**
 * Сервис экспорта данных в CSV.
 */
public final class CsvExportService {

    private static final String SEPARATOR = ";";
    private static final String NEWLINE = "\n";

    private CsvExportService() {}

    /**
     * Экспортировать список строк в CSV-файл.
     *
     * @param headerColumns количество столбцов в заголовке
     * @param rowMapper     функция маппинга строки данных в массив строк
     * @param data          список данных
     * @return путь к созданному файлу
     */
    public static Path export(int headerColumns, Function<List<String>, String> rowMapper,
                               List<List<String>> data) throws IOException {
        Path file = Files.createTempFile("export_", ".csv");
        StringBuilder sb = new StringBuilder();

        // Заголовок
        for (int i = 0; i < headerColumns; i++) {
            if (i > 0) sb.append(SEPARATOR);
            sb.append("Column").append(i + 1);
        }
        sb.append(NEWLINE);

        // Данные
        for (List<String> row : data) {
            sb.append(rowMapper.apply(row)).append(NEWLINE);
        }

        Files.writeString(file, sb.toString());
        return file;
    }

    /**
     * Экспортировать с кастомным заголовком.
     */
    public static Path exportWithHeader(List<String> headers, List<List<String>> data) throws IOException {
        Path file = Files.createTempFile("export_", ".csv");
        StringBuilder sb = new StringBuilder();

        // Заголовок
        for (int i = 0; i < headers.size(); i++) {
            if (i > 0) sb.append(SEPARATOR);
            sb.append(headers.get(i));
        }
        sb.append(NEWLINE);

        // Данные
        for (List<String> row : data) {
            for (int i = 0; i < row.size(); i++) {
                if (i > 0) sb.append(SEPARATOR);
                sb.append(row.get(i));
            }
            sb.append(NEWLINE);
        }

        Files.writeString(file, sb.toString());
        return file;
    }
}
