package br.com.wwlima.naja.domain;

import java.nio.file.Path;
import java.util.List;

/**
 * Resultado agregado de uma auditoria de projeto. Preserva cópias imutáveis dos relatórios por arquivo e dos erros de leitura, além de registrar limiar e contagens para exibição pela interface.
 */
public record AuditProjectReport(
        Path projectRoot,
        int threshold,
        int scannedFiles,
        int filesWithFindings,
        int filesWithParseErrors,
        List<AuditFileReport> fileReports,
        List<String> errors) {

    public AuditProjectReport {
        fileReports = List.copyOf(fileReports);
        errors = List.copyOf(errors);
    }
}
