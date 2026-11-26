package br.com.mercadinho.service;

import br.com.mercadinho.domain.*;
import br.com.mercadinho.dto.Dtos.*;
import br.com.mercadinho.repository.*;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;

/**
 * Ciclo da venda. Ordem das travas, sempre a mesma para não haver deadlock: venda, caixa, produtos (por id).
 */
@Service
public class VendaService {

    private final VendaRepository vendas;
    private final CaixaRepository caixas;
    private final ProdutoRepository produtos;
    private final MovimentoEstoqueRepository movimentos;

    public VendaService(VendaRepository vendas, CaixaRepository caixas, ProdutoRepository produtos,
                        MovimentoEstoqueRepository movimentos) {
        this.vendas = vendas;
        this.caixas = caixas;
        this.produtos = produtos;
        this.movimentos = movimentos;
    }

    @Transactional
    public VendaDto abrir(String operador) {
        Caixa caixa = caixaAberto();
        if (vendas.findFirstByStatus(StatusVenda.ABERTA).isPresent()) {
            throw new RegraDeNegocioException("Já existe uma venda em andamento");
        }
        try {
            return VendaDto.from(vendas.saveAndFlush(new Venda(caixa, operador)));
        } catch (DataIntegrityViolationException concorrente) {
            throw new RegraDeNegocioException("Já existe uma venda em andamento");
        }
    }

    @Transactional(readOnly = true)
    public Optional<VendaDto> atual() {
        return vendas.findFirstByStatus(StatusVenda.ABERTA).map(VendaDto::from);
    }

    @Transactional
    public VendaDto adicionarItem(Long vendaId, ItemRequest r) {
        Venda venda = abertaTravada(vendaId);
        String codigo = r.codigo() == null ? "" : r.codigo().trim();
        ItemVenda item = EtiquetaBalanca.parece(codigo)
                ? itemPesado(venda, codigo, r.quantidade())
                : itemComum(venda, codigo, r.produtoId(), r.quantidade());

        // Aviso antecipado ao operador. A conferência que vale é a da finalização, com o produto travado.
        BigDecimal naVenda = venda.itensAtivos().stream()
                .filter(i -> i.getProduto().getId().equals(item.getProduto().getId()))
                .map(ItemVenda::getQuantidade).reduce(item.getQuantidade(), BigDecimal::add);
        exigirSaldo(item.getProduto(), naVenda);

        venda.getItens().add(item);
        vendas.flush();
        return VendaDto.from(venda);
    }

    @Transactional
    public VendaDto cancelarItem(Long vendaId, Long itemId) {
        Venda venda = abertaTravada(vendaId);
        ItemVenda item = venda.itensAtivos().stream().filter(i -> i.getId().equals(itemId)).findFirst()
                .orElseThrow(() -> new NaoEncontradoException("Item " + itemId + " não encontrado na venda"));
        item.cancelar();
        return VendaDto.from(venda);
    }

    @Transactional
    public VendaDto cancelar(Long vendaId) {
        Venda venda = abertaTravada(vendaId);
        venda.cancelar();
        return VendaDto.from(venda);
    }

    /**
     * Recebe e conclui numa única transação: ou entram os pagamentos, a baixa de estoque e o encerramento, ou
     * nada. Assim não existe venda paga sem baixa, nem dinheiro registrado numa venda recusada.
     */
    @Transactional
    public VendaDto finalizar(Long vendaId, FinalizarRequest r) {
        Venda venda = abertaTravada(vendaId);
        caixaAberto();
        if (venda.itensAtivos().isEmpty()) {
            throw new RegraDeNegocioException("A venda não tem itens");
        }
        BigDecimal pago = r.pagamentos().stream().map(PagamentoRequest::valor).reduce(Money.ZERO, BigDecimal::add);
        if (pago.compareTo(venda.total()) != 0) {
            throw new RegraDeNegocioException("A soma dos pagamentos (" + pago + ") difere do total (" + venda.total() + ")");
        }
        for (PagamentoRequest p : r.pagamentos()) {
            BigDecimal valor = Money.of(p.valor());
            BigDecimal recebido = p.valorRecebido() == null ? valor : Money.of(p.valorRecebido());
            if (recebido.compareTo(valor) < 0) {
                throw new RegraDeNegocioException("Valor recebido é menor que o valor a pagar");
            }
            if (p.forma() != FormaPagamento.DINHEIRO && recebido.compareTo(valor) != 0) {
                throw new RegraDeNegocioException("Só há troco em pagamento em dinheiro");
            }
            venda.getPagamentos().add(new Pagamento(venda, p.forma(), valor, recebido));
        }
        baixarEstoque(venda);
        venda.finalizar();
        return VendaDto.from(venda);
    }

    private void baixarEstoque(Venda venda) {
        Map<Long, BigDecimal> porProduto = new TreeMap<>(); // ordenado por id: ordem fixa das travas
        venda.itensAtivos().forEach(i -> porProduto.merge(i.getProduto().getId(), i.getQuantidade(), BigDecimal::add));
        porProduto.forEach((id, quantidade) -> {
            Produto p = produtos.findByIdForUpdate(id)
                    .orElseThrow(() -> new NaoEncontradoException("Produto " + id + " não encontrado"));
            exigirSaldo(p, quantidade);
            p.baixar(quantidade);
            movimentos.save(new MovimentoEstoque(p, TipoMovimento.SAIDA_VENDA, quantidade.negate(),
                    "venda " + venda.getId()));
        });
    }

    private ItemVenda itemPesado(Venda venda, String codigo, BigDecimal quantidade) {
        if (quantidade != null && quantidade.compareTo(BigDecimal.ONE) != 0) {
            throw new RegraDeNegocioException("Etiqueta de balança é lida uma vez por pacote, sem multiplicador");
        }
        EtiquetaBalanca etiqueta = EtiquetaBalanca.ler(codigo)
                .orElseThrow(() -> new RegraDeNegocioException("Etiqueta inválida (dígito verificador não confere)"));
        Produto p = produtos.findByCodigoBalanca(etiqueta.codigoProduto()).filter(Produto::isAtivo)
                .orElseThrow(() -> new NaoEncontradoException("Nenhum produto com o código de balança " + etiqueta.codigoProduto()));
        // o peso é deduzido do preço atual por quilo; o valor cobrado é o da etiqueta
        BigDecimal peso = etiqueta.total().divide(p.getPreco(), 3, RoundingMode.HALF_UP);
        if (peso.signum() == 0) {
            throw new RegraDeNegocioException("Etiqueta com valor zerado ou pequeno demais");
        }
        return new ItemVenda(venda, p, peso, etiqueta.total());
    }

    private ItemVenda itemComum(Venda venda, String codigo, Long produtoId, BigDecimal informada) {
        Optional<Produto> achado = !codigo.isEmpty() ? produtos.findByCodigoBarras(codigo)
                : produtoId != null ? produtos.findById(produtoId) : Optional.empty();
        Produto p = achado.filter(Produto::isAtivo)
                .orElseThrow(() -> new NaoEncontradoException("Produto não encontrado: " + (codigo.isEmpty() ? produtoId : codigo)));
        if (p.getUnidade() == Unidade.KG && informada == null) {
            throw new RegraDeNegocioException("Informe o peso de " + p.getNome() + " (ex.: 0,350*código) ou leia a etiqueta");
        }
        BigDecimal quantidade = informada == null ? BigDecimal.ONE : informada;
        ProdutoService.conferirQuantidade(p, quantidade);
        BigDecimal total = Money.of(p.getPreco().multiply(quantidade));
        if (total.signum() == 0) {
            throw new RegraDeNegocioException("Quantidade pequena demais");
        }
        return new ItemVenda(venda, p, quantidade, total);
    }

    private static void exigirSaldo(Produto p, BigDecimal quantidade) {
        if (p.getEstoqueAtual().compareTo(quantidade) < 0) {
            throw new RegraDeNegocioException("Estoque insuficiente de " + p.getNome() + ": há "
                    + p.getEstoqueAtual().stripTrailingZeros().toPlainString() + " " + p.getUnidade());
        }
    }

    private Caixa caixaAberto() {
        return caixas.findByStatusForShare(StatusCaixa.ABERTO)
                .orElseThrow(() -> new RegraDeNegocioException("Abra o caixa antes de vender"));
    }

    private Venda abertaTravada(Long id) {
        Venda v = vendas.findByIdForUpdate(id)
                .orElseThrow(() -> new NaoEncontradoException("Venda " + id + " não encontrada"));
        if (v.getStatus() != StatusVenda.ABERTA) {
            throw new RegraDeNegocioException("A venda " + id + " já foi encerrada");
        }
        return v;
    }
}
