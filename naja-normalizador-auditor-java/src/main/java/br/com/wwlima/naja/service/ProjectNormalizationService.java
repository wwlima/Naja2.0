package br.com.wwlima.naja.service;

import br.com.wwlima.naja.domain.NormalizationReport;
import java.io.IOException;
import java.nio.file.Path;

/**
 * Contrato de serviço para normalizar os arquivos elegíveis sob uma raiz de projeto e obter um relatório da execução.
 */
public interface ProjectNormalizationService {
    NormalizationReport normalize(Path root) throws IOException;
}
