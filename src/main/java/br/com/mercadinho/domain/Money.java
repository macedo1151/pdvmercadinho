package br.com.mercadinho.domain;

import java.math.BigDecimal;
import java.math.RoundingMode;

/** Operações monetárias em BigDecimal com 2 casas. Nunca usar double para dinheiro. */
public final class Money {

    public static final BigDecimal ZERO = BigDecimal.ZERO.setScale(2);

    private Money() {
    }

    public static BigDecimal of(BigDecimal valor) {
        return valor.setScale(2, RoundingMode.HALF_UP);
    }
}
