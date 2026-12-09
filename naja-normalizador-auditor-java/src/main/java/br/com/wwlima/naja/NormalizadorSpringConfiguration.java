package br.com.wwlima.naja;

import br.com.wwlima.naja.ui.MainView;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;
import br.com.wwlima.naja.persistence.NormalizationHistoryRepository;
import br.com.wwlima.naja.service.ProjectAuditService;
import br.com.wwlima.naja.service.ProjectNormalizationService;

@SpringBootApplication
/**
 * Configura o contexto Spring da aplicação desktop NAJA. Declara o ponto de composição da interface JavaFX e permite que serviços e repositórios sejam injetados pelo contêiner sem iniciar servidor web.
 */
public class NormalizadorSpringConfiguration {
    @Bean
    MainView mainView(ProjectNormalizationService normalizationService,
                      ProjectAuditService auditService,
                      NormalizationHistoryRepository historyRepository) {
        return new MainView(normalizationService, auditService, historyRepository);
    }
}
