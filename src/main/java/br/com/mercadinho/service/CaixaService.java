package br.com.mercadinho.service;

import br.com.mercadinho.domain.*;
import br.com.mercadinho.dto.Dtos.CaixaDto;
import br.com.mercadinho.repository.CaixaRepository;
import br.com.mercadinho.repository.VendaRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.EnumMap;
import java.util.Map;
import java.util.Optional;

@Service
public class CaixaService {

    private final CaixaRepository caixas;
    private final VendaRepository vendas;

    public CaixaService(CaixaRepository caixas, VendaRepository vendas) {
        this.caixas = caixas;
        this.vendas = vendas;
    }

    @Transactional
    public CaixaDto abrir(BigDecimal valorAbertura, String operador) {
        if (caixas.findFirstByStatus(StatusCaixa.ABERTO).isPresent()) {
            throw new RegraDeNegocioException("Já existe um caixa aberto");
        }
        try {
            return resumo(caixas.saveAndFlush(new Caixa(Money.of(valorAbertura), operador)));
        } catch (DataIntegrityViolationException concorrente) {
            throw new RegraDeNegocioException("Já existe um caixa aberto");
        }
    }

    @Transactional(readOnly = true)
    public Optional<CaixaDto> atual() {
        return caixas.findFirstByStatus(StatusCaixa.ABERTO).map(this::resumo);
    }

    /** A trava exclusiva espera as vendas em finalização e impede que novas entrem durante o resumo. */
    @Transactional
    public CaixaDto fechar(BigDecimal valorContado) {
        Caixa caixa = caixas.findByStatusForUpdate(StatusCaixa.ABERTO)
                .orElseThrow(() -> new RegraDeNegocioException("Não há caixa aberto"));
        if (vendas.findFirstByStatus(StatusVenda.ABERTA).isPresent()) {
            throw new RegraDeNegocioException("Finalize ou cancele a venda em andamento antes de fechar o caixa");
        }
        caixa.fechar(Money.of(valorContado));
        return resumo(caixa);
    }

    private CaixaDto resumo(Caixa caixa) {
        Map<FormaPagamento, BigDecimal> porForma = new EnumMap<>(FormaPagamento.class);
        for (FormaPagamento f : FormaPagamento.values()) {
            porForma.put(f, Money.ZERO);
        }
        vendas.findByCaixaIdAndStatus(caixa.getId(), StatusVenda.FINALIZADA).forEach(v ->
                v.getPagamentos().forEach(p -> porForma.merge(p.getForma(), p.getValor(), BigDecimal::add)));
        BigDecimal total = porForma.values().stream().reduce(Money.ZERO, BigDecimal::add);
        // o troco já saiu da gaveta: só entra no esperado o valor que abateu as vendas
        BigDecimal esperado = caixa.getValorAbertura().add(porForma.get(FormaPagamento.DINHEIRO));
        BigDecimal diferenca = caixa.getValorContado() == null ? null : caixa.getValorContado().subtract(esperado);
        return new CaixaDto(caixa.getId(), caixa.getStatus(), caixa.getOperador(), caixa.getAbertoEm(),
                caixa.getFechadoEm(), caixa.getValorAbertura(), porForma, total, esperado,
                caixa.getValorContado(), diferenca);
    }
}
