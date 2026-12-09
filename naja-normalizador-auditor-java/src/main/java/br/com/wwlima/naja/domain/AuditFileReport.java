package br.com.wwlima.naja.domain;

import java.nio.file.Path;

/**
 * Resultado imutável da análise de um único arquivo-fonte Java, incluindo o caminho analisado, o relatório formatado, a indicação de achados e eventuais erros de sintaxe.
 */
public record AuditFileReport(
        Path source,
        String report,
        boolean hasFindings,
        boolean hasParseErrors) {
}
