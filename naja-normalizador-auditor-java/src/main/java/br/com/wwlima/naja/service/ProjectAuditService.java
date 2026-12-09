package br.com.wwlima.naja.service;

import br.com.wwlima.naja.domain.AuditProjectReport;

import java.io.IOException;
import java.nio.file.Path;

/**
 * Contrato de serviço para auditar uma raiz de projeto com limiar de complexidade cognitiva definido pelo chamador.
 */
public interface ProjectAuditService {
    AuditProjectReport audit(Path root, int cognitiveComplexityThreshold) throws IOException;
}
