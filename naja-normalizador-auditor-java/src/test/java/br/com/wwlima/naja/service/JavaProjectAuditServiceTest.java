package br.com.wwlima.naja.service;

import br.com.wwlima.naja.domain.AuditProjectReport;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Define JavaProjectAuditServiceTest, integrante do projeto NAJA. A classe concentra a responsabilidade indicada por seu nome e colabora com as demais camadas sem executar tarefas alheias ao seu papel.
 */
class JavaProjectAuditServiceTest {
    @TempDir
    Path temporaryDirectory;

    private final JavaProjectAuditService service = new JavaProjectAuditService();

    @Test
    void auditsJavaSourcesAndSkipsBuildFolders() throws Exception {
        Path source = temporaryDirectory.resolve("src/main/java/Sample.java");
        Files.createDirectories(source.getParent());
        Files.writeString(source, """
                import java.util.Map;
                /**
                 * Define JavaProjectAuditServiceTest, integrante do projeto NAJA. A classe concentra a responsabilidade indicada por seu nome e colabora com as demais camadas sem executar tarefas alheias ao seu papel.
                 */
                class Sample {
                    void run(boolean active) {
                        if (active) {
                            System.out.println("same text");
                        } else {
                            System.out.println("same text");
                        }
                    }
                    int classify(int value) {
                        return switch (value) {
                            case 1 -> 1;
                            default -> 0;
                        };
                    }
                }
                """);
        Path ignoredSource = temporaryDirectory.resolve("target/generated/Generated.java");
        Files.createDirectories(ignoredSource.getParent());
        Files.writeString(ignoredSource, "class Generated { }");
        Files.writeString(temporaryDirectory.resolve("README.md"), "not Java");

        String originalSource = Files.readString(source);
        AuditProjectReport report = service.audit(temporaryDirectory, 0);

        assertEquals(originalSource, Files.readString(source), "A auditoria deve ser somente leitura.");
        assertEquals(1, report.scannedFiles());
        assertEquals(1, report.filesWithFindings());
        assertEquals(0, report.filesWithParseErrors());
        assertTrue(report.fileReports().getFirst().report().contains("COMPLEXIDADE COGNITIVA"));
        assertTrue(report.fileReports().getFirst().report().contains("TEXTOS LITERAIS DUPLICADOS"));
        assertTrue(report.fileReports().getFirst().report().contains("IMPORTS SEM USO"));
    }

    @Test
    void rejectsNegativeComplexityThreshold() {
        assertThrows(IllegalArgumentException.class, () -> service.audit(temporaryDirectory, -1));
    }
}
