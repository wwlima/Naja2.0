package br.com.wwlima.naja.domain;

import lombok.Builder;
import lombok.Data;

import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.List;

@Data
@Builder
/**
 * Registra os dados de uma execução de normalização, incluindo raiz do projeto, instante, quantidade de fontes analisados, caminhos alterados e erros recuperáveis de leitura ou escrita. Lombok fornece construtor fluente e acessores usados pela interface e pelo repositório.
 */
public class NormalizationReport {
    private Long id;
    private Path projectRoot;
    private LocalDateTime executedAt;
    private int scannedFiles;
    private List<Path> changedFiles;
    private List<String> errors;
/**
 * Calcula a quantidade de caminhos alterados, tratando uma lista ausente como zero para tolerar relatórios parcialmente construídos.
 * @return resultado produzido pela operação
 */

    public int getChangedCount() {
        return changedFiles == null ? 0 : changedFiles.size();
    }
}
