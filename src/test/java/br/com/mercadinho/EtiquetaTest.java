package br.com.mercadinho;

import br.com.mercadinho.domain.Ean13;
import br.com.mercadinho.domain.EtiquetaBalanca;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;

class EtiquetaTest {

    @Test
    void calculaODigitoVerificador() {
        assertThat(Ean13.completar("400638133393")).isEqualTo("4006381333931");
        assertThat(Ean13.valido("4006381333931")).isTrue();
        assertThat(Ean13.valido("4006381333932")).isFalse();
    }

    @Test
    void leCodigoDoProdutoEValor() {
        EtiquetaBalanca e = EtiquetaBalanca.ler(Ean13.completar("200001000799")).orElseThrow();
        assertThat(e.codigoProduto()).isEqualTo("00001");
        assertThat(e.total()).isEqualByComparingTo(new BigDecimal("7.99"));
    }

    @Test
    void recusaEtiquetaComDigitoErrado() {
        String certa = Ean13.completar("200001000799");
        String errada = certa.substring(0, 12) + (certa.charAt(12) == '0' ? '1' : '0');
        assertThat(EtiquetaBalanca.ler(errada)).isEmpty();
    }
}
