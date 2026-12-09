package br.com.wwlima.naja.persistence;

import br.com.wwlima.naja.domain.NormalizationReport;
import br.com.wwlima.naja.domain.RunSummary;
import java.sql.SQLException;
import java.util.List;

/**
 * Porta de persistência que abstrai a gravação e a consulta das execuções de normalização, mantendo os serviços de interface independentes da tecnologia concreta de banco de dados.
 */
public interface NormalizationHistoryRepository {
    void save(NormalizationReport report) throws SQLException;
    List<RunSummary> findRecent(int limit) throws SQLException;
}
