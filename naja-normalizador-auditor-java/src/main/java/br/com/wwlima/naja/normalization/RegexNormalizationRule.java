package br.com.wwlima.naja.normalization;

import java.text.Normalizer;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Implementa uma estratégia de normalização delimitada por expressão regular. O padrão precisa capturar o prefixo da construção, o conteúdo textual no grupo 2 e o sufixo no grupo 3 para que somente o conteúdo seja desacentuado.
 */
public final class RegexNormalizationRule implements TextNormalizationRule {
    private final Pattern pattern;
/**
 * Constrói a instância e inicializa as dependências necessárias para a responsabilidade desta classe.
 * @param pattern valor utilizado pela operação conforme o papel indicado pelo parâmetro
 * @return resultado produzido pela operação
 */

    public RegexNormalizationRule(Pattern pattern) {
        this.pattern = pattern;
    }
/**
 * Aplica a expressão regular sobre a fonte, remove marcas diacríticas somente do grupo que representa o texto-alvo e recompõe prefixo e sufixo sem expandir caracteres fora daquele argumento.
 * @param source valor utilizado pela operação conforme o papel indicado pelo parâmetro
 * @return resultado produzido pela operação
 */

    @Override
    public String apply(String source) {
        Matcher matcher = pattern.matcher(source);
        StringBuilder result = new StringBuilder();
        while (matcher.find()) {
            String normalized = Normalizer.normalize(matcher.group(2), Normalizer.Form.NFD)
                    .replaceAll("\\p{M}+", "");
            matcher.appendReplacement(result, Matcher.quoteReplacement(matcher.group(1) + normalized + matcher.group(3)));
        }
        matcher.appendTail(result);
        return result.toString();
    }
}
