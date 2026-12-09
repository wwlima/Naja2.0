package br.com.wwlima.naja.normalization;

/**
 * Abstração da operação que aplica as regras de normalização a um fragmento de código-fonte, permitindo injetar implementações alternativas nos serviços e testes.
 */
public interface TextNormalizer {
    String normalize(String source);
}
