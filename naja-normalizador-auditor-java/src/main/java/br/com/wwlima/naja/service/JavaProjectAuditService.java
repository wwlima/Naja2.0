package br.com.wwlima.naja.service;

import br.com.wwlima.naja.audit.SourceAuditor;
import br.com.wwlima.naja.domain.AuditFileReport;
import br.com.wwlima.naja.domain.AuditProjectReport;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.nio.file.FileVisitResult;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.SimpleFileVisitor;
import java.nio.file.attribute.BasicFileAttributes;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;

@Service
/**
 * Percorre recursivamente um diretório Java, ignora pastas geradas e delega cada fonte ao analisador AST. Agrega relatórios e erros por arquivo sem alterar o conteúdo do projeto.
 */
public final class JavaProjectAuditService implements ProjectAuditService {
    private static final Set<String> IGNORED_DIRECTORIES = Set.of(".git", "target", ".settings", ".idea", ".mvn");
/**
 * Valida a raiz e o limiar, percorre fontes Java fora das pastas ignoradas e consolida achados, erros de sintaxe e falhas de acesso em um relatório.
 * @param root valor utilizado pela operação conforme o papel indicado pelo parâmetro
 * @param cognitiveComplexityThreshold valor utilizado pela operação conforme o papel indicado pelo parâmetro
 * @return resultado produzido pela operação
 * @throws IOException quando a operação não pode concluir a tarefa solicitada
 */

    @Override
    public AuditProjectReport audit(Path root, int cognitiveComplexityThreshold) throws IOException {
        if (cognitiveComplexityThreshold < 0) {
            throw new IllegalArgumentException("O limiar de complexidade deve ser maior ou igual a zero.");
        }
        Path projectRoot = root.toAbsolutePath().normalize();
        if (!Files.isDirectory(projectRoot)) {
            throw new IllegalArgumentException("O caminho informado não é um diretório válido.");
        }

        List<AuditFileReport> reports = new ArrayList<>();
        List<String> errors = new ArrayList<>();
        int[] scanned = {0};
        int[] findings = {0};
        int[] parseErrors = {0};

        Files.walkFileTree(projectRoot, new SimpleFileVisitor<>() {
/**
 * Executa a operação preVisitDirectory no contexto desta classe, aplicando as validações e preservando as invariantes do componente.
 * @param directory valor utilizado pela operação conforme o papel indicado pelo parâmetro
 * @param attributes valor utilizado pela operação conforme o papel indicado pelo parâmetro
 * @return resultado produzido pela operação
 */
            @Override
            public FileVisitResult preVisitDirectory(Path directory, BasicFileAttributes attributes) {
                Path name = directory.getFileName();
                if (!directory.equals(projectRoot) && name != null && IGNORED_DIRECTORIES.contains(name.toString())) {
                    return FileVisitResult.SKIP_SUBTREE;
                }
                return FileVisitResult.CONTINUE;
            }
/**
 * Executa a operação visitFile no contexto desta classe, aplicando as validações e preservando as invariantes do componente.
 * @param file valor utilizado pela operação conforme o papel indicado pelo parâmetro
 * @param attributes valor utilizado pela operação conforme o papel indicado pelo parâmetro
 * @return resultado produzido pela operação
 */

            @Override
            public FileVisitResult visitFile(Path file, BasicFileAttributes attributes) {
                if (!file.getFileName().toString().toLowerCase(Locale.ROOT).endsWith(".java")) {
                    return FileVisitResult.CONTINUE;
                }
                scanned[0]++;
                try {
                    AuditFileReport report = SourceAuditor.analyzeFile(file, cognitiveComplexityThreshold);
                    reports.add(report);
                    if (report.hasFindings()) findings[0]++;
                    if (report.hasParseErrors()) parseErrors[0]++;
                } catch (IOException | RuntimeException exception) {
                    errors.add(projectRoot.relativize(file) + " — " + exception.getMessage());
                }
                return FileVisitResult.CONTINUE;
            }
/**
 * Executa a operação visitFileFailed no contexto desta classe, aplicando as validações e preservando as invariantes do componente.
 * @param file valor utilizado pela operação conforme o papel indicado pelo parâmetro
 * @param exception valor utilizado pela operação conforme o papel indicado pelo parâmetro
 * @return resultado produzido pela operação
 */

            @Override
            public FileVisitResult visitFileFailed(Path file, IOException exception) {
                errors.add(projectRoot.relativize(file) + " — " + exception.getMessage());
                return FileVisitResult.CONTINUE;
            }
        });

        return new AuditProjectReport(projectRoot, cognitiveComplexityThreshold, scanned[0], findings[0],
                parseErrors[0], reports, errors);
    }
}
