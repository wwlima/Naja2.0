package br.com.wwlima.naja.normalization;

import org.springframework.stereotype.Component;

import java.util.List;
import java.util.regex.Pattern;

@Component
/**
 * Compõe regras específicas para mensagens de console, argumentos de exceções, anotações DisplayName e chamadas comuns de logger. Mantém textos Java fora desses contextos inalterados.
 */
public final class TargetedAsciiTextNormalizer implements TextNormalizer {
    private static final String ARGUMENT = "([^\\r\\n]*?)";
    private final List<TextNormalizationRule> rules;
/**
 * Constrói a instância e inicializa as dependências necessárias para a responsabilidade desta classe.
 * @return resultado produzido pela operação
 */

    public TargetedAsciiTextNormalizer() {
        this(List.of(
                new RegexNormalizationRule(Pattern.compile("(System\\.(?:out|err)\\.(?:print|println|printf)\\s*\\()" + ARGUMENT + "(\\);)")),
                new RegexNormalizationRule(Pattern.compile("(\\bnew\\s+\\w*(?:Exception|Error)\\s*\\()" + ARGUMENT + "(\\))")),
                new RegexNormalizationRule(Pattern.compile("(@DisplayName\\s*\\(\\s*\")" + ARGUMENT + "(\"\\s*\\))")),
                new RegexNormalizationRule(Pattern.compile("(\\b(?:log|LOGGER|logger|LOG)\\.(?:trace|debug|info|warn|error|fatal)\\s*\\()" + ARGUMENT + "(\\);)"))
        ));
    }
/**
 * Constrói a instância e inicializa as dependências necessárias para a responsabilidade desta classe.
 * @param rules valor utilizado pela operação conforme o papel indicado pelo parâmetro
 * @return resultado produzido pela operação
 */

    public TargetedAsciiTextNormalizer(List<TextNormalizationRule> rules) {
        this.rules = List.copyOf(rules);
    }
/**
 * Aplica em sequência as estratégias configuradas e devolve o texto resultante, mantendo a ordem explícita das regras.
 * @param source valor utilizado pela operação conforme o papel indicado pelo parâmetro
 * @return resultado produzido pela operação
 */

    @Override
    public String normalize(String source) {
        String result = source;
        for (TextNormalizationRule rule : rules) result = rule.apply(result);
        return result;
    }
}
