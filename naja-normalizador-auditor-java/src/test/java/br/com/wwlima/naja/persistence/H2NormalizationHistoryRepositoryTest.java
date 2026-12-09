package br.com.wwlima.naja.persistence;

import br.com.wwlima.naja.domain.NormalizationReport;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.jdbc.datasource.DriverManagerDataSource;

import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

/**
 * Define H2NormalizationHistoryRepositoryTest, integrante do projeto NAJA. A classe concentra a responsabilidade indicada por seu nome e colabora com as demais camadas sem executar tarefas alheias ao seu papel.
 */
class H2NormalizationHistoryRepositoryTest {
    @TempDir Path tempDir;

    @Test
    void persistsRunAndChangedFileInLocalDatabase() throws Exception {
        Path db = tempDir.resolve("normalizer-db");
        var dataSource = new DriverManagerDataSource("jdbc:h2:file:" + db + ";DB_CLOSE_ON_EXIT=FALSE", "sa", "");
        var repository = new H2NormalizationHistoryRepository(dataSource);
        var report = NormalizationReport.builder().projectRoot(tempDir).executedAt(LocalDateTime.now())
                .scannedFiles(3).changedFiles(List.of(Path.of("src/main/java/App.java"))).errors(List.of()).build();
        repository.save(report);

        assertNotNull(report.getId());
        var history = new H2NormalizationHistoryRepository(dataSource).findRecent(10);
        assertEquals(1, history.size());
        assertEquals(3, history.getFirst().scannedFiles());
        assertEquals(1, history.getFirst().changedFiles());
    }
}
