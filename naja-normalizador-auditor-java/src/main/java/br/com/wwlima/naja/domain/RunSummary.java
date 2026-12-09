package br.com.wwlima.naja.domain;

import java.time.LocalDateTime;

/**
 * Representa uma linha resumida do histórico persistido, com identificação, projeto, data de execução e contagens de arquivos analisados, alterados e com falha.
 */
public record RunSummary(long id, String projectRoot, LocalDateTime executedAt,
                         int scannedFiles, int changedFiles, int errorCount) { }
