package br.com.wwlima.naja.normalization;

@FunctionalInterface
/**
 * Contrato Strategy de uma regra de normalização de texto. Cada implementação recebe uma linha-fonte e devolve sua transformação sem assumir responsabilidade por leitura ou gravação de arquivos.
 */
public interface TextNormalizationRule {
    String apply(String source);
}
