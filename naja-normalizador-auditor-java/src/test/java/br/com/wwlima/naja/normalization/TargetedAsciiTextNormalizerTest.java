package br.com.wwlima.naja.normalization;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Define TargetedAsciiTextNormalizerTest, integrante do projeto NAJA. A classe concentra a responsabilidade indicada por seu nome e colabora com as demais camadas sem executar tarefas alheias ao seu papel.
 */
class TargetedAsciiTextNormalizerTest {
    private final TextNormalizer normalizer = new TargetedAsciiTextNormalizer();

    @Test void normalizesOnlyTargetedTextArguments() {
        String source = "System.out.println(\"Olá, ação!\");\n" +
                "throw new IllegalArgumentException(\"Condição inválida\");\n" +
                "@DisplayName(\"Execução rápida\")\n" +
                "LOGGER.info(\"Usuário autenticado\");\n" +
                "String mensagem = \"Olá\";";
        String expected = "System.out.println(\"Ola, acao!\");\n" +
                "throw new IllegalArgumentException(\"Condicao invalida\");\n" +
                "@DisplayName(\"Execucao rapida\")\n" +
                "LOGGER.info(\"Usuario autenticado\");\n" +
                "String mensagem = \"Olá\";";
        assertEquals(expected, normalizer.normalize(source));
    }

    @Test void leavesAsciiTextUnchanged() {
        String source = "System.err.printf(\"Hello %s\", nome);";
        assertEquals(source, normalizer.normalize(source));
    }
}
