package br.com.mercadinho.service;

import br.com.mercadinho.domain.*;
import br.com.mercadinho.dto.Dtos.ProdutoVendidoDto;
import br.com.mercadinho.dto.Dtos.RelatorioDto;
import br.com.mercadinho.repository.VendaRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.*;

@Service
public class RelatorioService {

    private final VendaRepository vendas;
    private final ZoneId zona;

    public RelatorioService(VendaRepository vendas, @Value("${pdv.fuso:America/Sao_Paulo}") ZoneId zona) {
        this.vendas = vendas;
        this.zona = zona;
    }

    /** Vendas finalizadas entre as datas (ambas inclusive), no fuso da loja. */
    @Transactional(readOnly = true)
    public RelatorioDto vendas(LocalDate de, LocalDate ate) {
        if (ate.isBefore(de)) {
            throw new RegraDeNegocioException("A data final é anterior à inicial");
        }
        List<Venda> lista = vendas.encerradasNoPeriodo(StatusVenda.FINALIZADA,
                de.atStartOfDay(zona).toInstant(), ate.plusDays(1).atStartOfDay(zona).toInstant());

        BigDecimal faturamento = Money.ZERO;
        Map<FormaPagamento, BigDecimal> porForma = new EnumMap<>(FormaPagamento.class);
        Map<Long, ProdutoVendidoDto> porProduto = new HashMap<>();
        for (Venda v : lista) {
            faturamento = faturamento.add(v.total());
            v.getPagamentos().forEach(p -> porForma.merge(p.getForma(), p.getValor(), BigDecimal::add));
            for (ItemVenda i : v.itensAtivos()) {
                Produto p = i.getProduto();
                porProduto.merge(p.getId(),
                        new ProdutoVendidoDto(p.getNome(), p.getUnidade(), i.getQuantidade(), i.getTotal()),
                        (a, b) -> new ProdutoVendidoDto(a.produto(), a.unidade(),
                                a.quantidade().add(b.quantidade()), a.receita().add(b.receita())));
            }
        }
        BigDecimal ticket = lista.isEmpty() ? Money.ZERO
                : faturamento.divide(BigDecimal.valueOf(lista.size()), 2, RoundingMode.HALF_UP);
        return new RelatorioDto(de, ate, lista.size(), faturamento, ticket, porForma,
                porProduto.values().stream().sorted(Comparator.comparing(ProdutoVendidoDto::receita).reversed()).toList());
    }
}
