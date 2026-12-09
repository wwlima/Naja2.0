package br.com.wwlima.naja.service;

import br.com.wwlima.naja.domain.NormalizationReport;
import br.com.wwlima.naja.normalization.TextNormalizer;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.FileVisitResult;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.SimpleFileVisitor;
import java.nio.file.attribute.BasicFileAttributes;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;

@Service
/**
 * Percorre arquivos Java elegíveis, aplica o normalizador linha a linha, preserva os finais de linha e grava somente fontes cujo conteúdo efetivamente mudou. Erros por arquivo são acumulados no relatório para não interromper toda a execução.
 */
public final class JavaProjectNormalizationService implements ProjectNormalizationService {
    private static final Set<String> TEXT_EXTENSIONS = Set.of(".java");
    private static final Set<String> IGNORED_DIRECTORIES = Set.of(".git", "target", ".settings", ".idea", ".mvn");
    private final TextNormalizer textNormalizer;
/**
 * Constrói a instância e inicializa as dependências necessárias para a responsabilidade desta classe.
 * @param textNormalizer valor utilizado pela operação conforme o papel indicado pelo parâmetro
 * @return resultado produzido pela operação
 */

    public JavaProjectNormalizationService(TextNormalizer textNormalizer) {
        this.textNormalizer = textNormalizer;
    }
/**
 * Aplica em sequência as estratégias configuradas e devolve o texto resultante, mantendo a ordem explícita das regras.
 * @param root valor utilizado pela operação conforme o papel indicado pelo parâmetro
 * @return resultado produzido pela operação
 * @throws IOException quando a operação não pode concluir a tarefa solicitada
 */

    @Override
    public NormalizationReport normalize(Path root) throws IOException {
        Path projectRoot = root.toAbsolutePath().normalize();
        if (!Files.isDirectory(projectRoot)) throw new IllegalArgumentException("O caminho informado não é um diretório válido.");
        List<Path> changed = new ArrayList<>();
        List<String> errors = new ArrayList<>();
        int[] scanned = {0};

        Files.walkFileTree(projectRoot, new SimpleFileVisitor<>() {
/**
 * Executa a operação preVisitDirectory no contexto desta classe, aplicando as validações e preservando as invariantes do componente.
 * @param dir valor utilizado pela operação conforme o papel indicado pelo parâmetro
 * @param attrs valor utilizado pela operação conforme o papel indicado pelo parâmetro
 * @return resultado produzido pela operação
 */
            @Override
            public FileVisitResult preVisitDirectory(Path dir, BasicFileAttributes attrs) {
                Path name = dir.getFileName();
                if (!dir.equals(projectRoot) && name != null && IGNORED_DIRECTORIES.contains(name.toString()))
                    return FileVisitResult.SKIP_SUBTREE;
                return FileVisitResult.CONTINUE;
            }
/**
 * Executa a operação visitFile no contexto desta classe, aplicando as validações e preservando as invariantes do componente.
 * @param file valor utilizado pela operação conforme o papel indicado pelo parâmetro
 * @param attrs valor utilizado pela operação conforme o papel indicado pelo parâmetro
 * @return resultado produzido pela operação
 */

            @Override
            public FileVisitResult visitFile(Path file, BasicFileAttributes attrs) {
                String filename = file.getFileName().toString().toLowerCase(Locale.ROOT);
                if (TEXT_EXTENSIONS.stream().noneMatch(filename::endsWith)) return FileVisitResult.CONTINUE;
                scanned[0]++;
                try {
                    String original = Files.readString(file, StandardCharsets.UTF_8);
                    String normalized = normalizePreservingLineEndings(original);
                    if (!original.equals(normalized)) {
                        Files.writeString(file, normalized, StandardCharsets.UTF_8);
                        changed.add(projectRoot.relativize(file));
                    }
                } catch (Exception ex) {
                    errors.add(projectRoot.relativize(file) + " — " + ex.getMessage());
                }
                return FileVisitResult.CONTINUE;
            }
/**
 * Executa a operação visitFileFailed no contexto desta classe, aplicando as validações e preservando as invariantes do componente.
 * @param file valor utilizado pela operação conforme o papel indicado pelo parâmetro
 * @param ex valor utilizado pela operação conforme o papel indicado pelo parâmetro
 * @return resultado produzido pela operação
 */

            @Override
            public FileVisitResult visitFileFailed(Path file, IOException ex) {
                errors.add(projectRoot.relativize(file) + " — " + ex.getMessage());
                return FileVisitResult.CONTINUE;
            }
        });

        return NormalizationReport.builder().projectRoot(projectRoot).executedAt(LocalDateTime.now())
                .scannedFiles(scanned[0]).changedFiles(List.copyOf(changed)).errors(List.copyOf(errors)).build();
    }
/**
 * Divide o conteúdo nos terminadores de linha, normaliza cada linha individualmente e recompõe CRLF ou LF conforme encontrado, sem alterar o formato de fim de linha.
 * @param source valor utilizado pela operação conforme o papel indicado pelo parâmetro
 * @return resultado produzido pela operação
 */

    private String normalizePreservingLineEndings(String source) {
        StringBuilder result = new StringBuilder(source.length());
        int start = 0;
        for (int i = 0; i < source.length(); i++) {
            char current = source.charAt(i);
            if (current == '\n') {
                int end = i > start && source.charAt(i - 1) == '\r' ? i - 1 : i;
                result.append(textNormalizer.normalize(source.substring(start, end)));
                if (end < i) result.append('\r');
                result.append('\n');
                start = i + 1;
            }
        }
        if (start < source.length()) result.append(textNormalizer.normalize(source.substring(start)));
        return result.toString();
    }
}
