package br.com.mercadinho.domain;

import java.math.BigDecimal;
import java.util.Optional;

/**
 * Etiqueta impressa pela balança, no formato adotado por este projeto:
 *
 * <pre>2 PPPPP VVVVVV D</pre>
 *
 * {@code 2} marca código interno da loja, {@code PPPPP} é o código do produto na balança, {@code VVVVVV} é o
 * preço total em centavos e {@code D} é o dígito verificador EAN-13. Balanças reais têm formatos configuráveis;
 * para usar outro, basta alterar esta classe.
 */
public record EtiquetaBalanca(String codigoProduto, BigDecimal total) {

    public static boolean parece(String codigo) {
        return codigo.length() == 13 && codigo.startsWith("2");
    }

    public static Optional<EtiquetaBalanca> ler(String codigo) {
        if (!parece(codigo) || !Ean13.valido(codigo)) {
            return Optional.empty();
        }
        return Optional.of(new EtiquetaBalanca(codigo.substring(1, 6),
                BigDecimal.valueOf(Long.parseLong(codigo.substring(6, 12)), 2)));
    }
}
