package br.com.mercadinho;

import br.com.mercadinho.domain.*;
import br.com.mercadinho.dto.Dtos.*;
import br.com.mercadinho.service.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.*;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
@ActiveProfiles("test")
class FluxoTest {

    @Autowired ProdutoService produtos;
    @Autowired VendaService vendas;
    @Autowired CaixaService caixa;
    @Autowired RelatorioService relatorios;
    @Autowired JdbcTemplate jdbc;

    ProdutoDto leite;
    ProdutoDto tomate;

    @BeforeEach
    void preparar() {
        for (String t : List.of("movimento_estoque", "pagamento", "item_venda", "venda", "caixa", "produto")) {
            jdbc.update("delete from " + t);
        }
        leite = produtos.criar(new ProdutoRequest("Leite", "7890000000031", null, Unidade.UN, n("5.29"), n("2"), n("10")));
        tomate = produtos.criar(new ProdutoRequest("Tomate", null, "00001", Unidade.KG, n("7.99"), n("1"), n("5")));
        caixa.abrir(n("100"), "ana");
    }

    @Test
    void vendaCompletaBaixaEstoqueEFechaOCaixa() {
        Long id = vendas.abrir("ana").id();
        vendas.adicionarItem(id, codigo(leite.codigoBarras(), "3"));
        VendaDto v = vendas.adicionarItem(id, codigo(etiqueta("00001", 400), null));
        assertThat(v.total()).isEqualByComparingTo("19.87"); // 15,87 + 4,00 da etiqueta
        assertThat(v.itens().get(1).quantidade()).isEqualByComparingTo("0.501");
        assertThat(saldo(leite)).isEqualByComparingTo("10"); // só baixa ao finalizar

        VendaDto fim = vendas.finalizar(id, new FinalizarRequest(List.of(
                new PagamentoRequest(FormaPagamento.PIX, n("10.00"), null),
                new PagamentoRequest(FormaPagamento.DINHEIRO, n("9.87"), n("20")))));

        assertThat(fim.status()).isEqualTo(StatusVenda.FINALIZADA);
        assertThat(fim.troco()).isEqualByComparingTo("10.13");
        assertThat(saldo(leite)).isEqualByComparingTo("7");
        assertThat(saldo(tomate)).isEqualByComparingTo("4.499");
        assertThat(somaDosMovimentos(leite)).isEqualByComparingTo("7");

        CaixaDto fechado = caixa.fechar(n("109.87"));
        assertThat(fechado.totalRecebido()).isEqualByComparingTo("19.87");
        assertThat(fechado.diferenca()).isEqualByComparingTo("0");

        LocalDate hoje = LocalDate.now(ZoneId.of("America/Sao_Paulo"));
        assertThat(relatorios.vendas(hoje, hoje).faturamento()).isEqualByComparingTo("19.87");
    }

    @Test
    void estoqueInsuficienteNaFinalizacaoNaoGravaNada() {
        Long id = vendas.abrir("ana").id();
        vendas.adicionarItem(id, codigo(etiqueta("00001", 400), null));
        vendas.adicionarItem(id, codigo(leite.codigoBarras(), "10"));
        // o saldo muda depois que o item entrou na venda
        jdbc.update("update produto set estoque_atual = 4 where id = ?", leite.id());

        assertThatThrownBy(() -> vendas.finalizar(id, pix("56.90"))).hasMessageContaining("Estoque insuficiente");
        assertThat(saldo(tomate)).isEqualByComparingTo("5");
        assertThat(vendas.atual()).isPresent();
        assertThat(jdbc.queryForObject("select count(*) from pagamento", Integer.class)).isZero();
    }

    @Test
    void avisaFaltaDeEstoqueJaAoLancarSomandoOsItensDaVenda() {
        Long id = vendas.abrir("ana").id();
        vendas.adicionarItem(id, codigo(leite.codigoBarras(), "8"));
        assertThatThrownBy(() -> vendas.adicionarItem(id, codigo(leite.codigoBarras(), "3")))
                .hasMessageContaining("Estoque insuficiente");
    }

    @Test
    void validaQuantidadePorUnidadeEPagamento() {
        Long id = vendas.abrir("ana").id();
        assertThatThrownBy(() -> vendas.adicionarItem(id, codigo(leite.codigoBarras(), "1.5"))).hasMessageContaining("inteira");
        assertThatThrownBy(() -> vendas.adicionarItem(id, new ItemRequest(null, tomate.id(), null))).hasMessageContaining("peso");
        vendas.adicionarItem(id, codigo(leite.codigoBarras(), null));
        assertThatThrownBy(() -> vendas.finalizar(id, pix("5.00"))).hasMessageContaining("difere do total");
        assertThatThrownBy(() -> vendas.finalizar(id, new FinalizarRequest(List.of(
                new PagamentoRequest(FormaPagamento.PIX, n("5.29"), n("10")))))).hasMessageContaining("troco");
    }

    @Test
    void itemCanceladoNaoContaENaoBaixa() {
        Long id = vendas.abrir("ana").id();
        VendaDto v = vendas.adicionarItem(id, codigo(leite.codigoBarras(), "2"));
        vendas.adicionarItem(id, codigo(leite.codigoBarras(), null));
        assertThat(vendas.cancelarItem(id, v.itens().get(0).id()).total()).isEqualByComparingTo("5.29");
        vendas.finalizar(id, pix("5.29"));
        assertThat(saldo(leite)).isEqualByComparingTo("9");
    }

    @Test
    void naoFechaCaixaComVendaAbertaNemAbreSegundaVenda() {
        Long id = vendas.abrir("ana").id();
        assertThatThrownBy(() -> caixa.fechar(n("100"))).hasMessageContaining("venda em andamento");
        assertThatThrownBy(() -> vendas.abrir("bia")).hasMessageContaining("em andamento");
        vendas.cancelar(id);
        caixa.fechar(n("100"));
        assertThatThrownBy(() -> vendas.abrir("ana")).hasMessageContaining("Abra o caixa");
    }

    @Test
    void finalizacoesSimultaneasConcluemUmaUnicaVez() throws Exception {
        Long id = vendas.abrir("ana").id();
        vendas.adicionarItem(id, codigo(leite.codigoBarras(), "2"));
        ExecutorService pool = Executors.newFixedThreadPool(8);
        List<Callable<Boolean>> tentativas = new ArrayList<>();
        for (int i = 0; i < 8; i++) {
            tentativas.add(() -> {
                try {
                    vendas.finalizar(id, pix("10.58"));
                    return true;
                } catch (RuntimeException e) {
                    return false;
                }
            });
        }
        long sucessos = 0;
        for (Future<Boolean> f : pool.invokeAll(tentativas)) {
            sucessos += f.get() ? 1 : 0;
        }
        pool.shutdown();
        assertThat(sucessos).isEqualTo(1);
        assertThat(saldo(leite)).isEqualByComparingTo("8");
    }

    private static BigDecimal n(String v) {
        return new BigDecimal(v);
    }

    private static ItemRequest codigo(String codigo, String qtd) {
        return new ItemRequest(codigo, null, qtd == null ? null : n(qtd));
    }

    private static FinalizarRequest pix(String valor) {
        return new FinalizarRequest(List.of(new PagamentoRequest(FormaPagamento.PIX, n(valor), null)));
    }

    private static String etiqueta(String produto, int centavos) {
        return Ean13.completar("2" + produto + "%06d".formatted(centavos));
    }

    private BigDecimal saldo(ProdutoDto p) {
        return jdbc.queryForObject("select estoque_atual from produto where id = ?", BigDecimal.class, p.id());
    }

    private BigDecimal somaDosMovimentos(ProdutoDto p) {
        return jdbc.queryForObject("select sum(quantidade) from movimento_estoque where produto_id = ?", BigDecimal.class, p.id());
    }
}
