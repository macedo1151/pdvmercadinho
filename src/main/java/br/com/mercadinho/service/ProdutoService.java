package br.com.mercadinho.service;

import br.com.mercadinho.domain.*;
import br.com.mercadinho.dto.Dtos.*;
import br.com.mercadinho.repository.MovimentoEstoqueRepository;
import br.com.mercadinho.repository.ProdutoRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

@Service
public class ProdutoService {

    private final ProdutoRepository produtos;
    private final MovimentoEstoqueRepository movimentos;

    public ProdutoService(ProdutoRepository produtos, MovimentoEstoqueRepository movimentos) {
        this.produtos = produtos;
        this.movimentos = movimentos;
    }

    @Transactional
    public ProdutoDto criar(ProdutoRequest r) {
        validar(r, null);
        Produto p = new Produto(r.unidade());
        aplicar(p, r);
        produtos.save(p);
        BigDecimal inicial = r.estoqueInicial();
        if (inicial != null && inicial.signum() > 0) {
            conferirQuantidade(p, inicial);
            p.repor(inicial);
            movimentos.save(new MovimentoEstoque(p, TipoMovimento.ENTRADA, inicial, "estoque inicial"));
        }
        return ProdutoDto.from(p);
    }

    /** A unidade e o saldo não mudam pela edição: saldo só se altera por movimento. */
    @Transactional
    public ProdutoDto atualizar(Long id, ProdutoRequest r) {
        Produto p = travar(id);
        if (p.getUnidade() != r.unidade()) {
            throw new RegraDeNegocioException("A unidade não pode ser alterada; cadastre outro produto");
        }
        validar(r, id);
        aplicar(p, r);
        return ProdutoDto.from(p);
    }

    /** Desativa e libera os códigos para um novo cadastro; o histórico de vendas continua intacto. */
    @Transactional
    public void desativar(Long id) {
        Produto p = travar(id);
        p.atualizar(p.getNome(), null, null, p.getPreco(), p.getEstoqueMinimo());
        p.desativar();
    }

    @Transactional
    public ProdutoDto entrada(Long id, EntradaRequest r) {
        Produto p = travar(id);
        conferirQuantidade(p, r.quantidade());
        p.repor(r.quantidade());
        movimentos.save(new MovimentoEstoque(p, TipoMovimento.ENTRADA, r.quantidade(),
                r.motivo() == null ? "entrada manual" : r.motivo()));
        return ProdutoDto.from(p);
    }

    @Transactional(readOnly = true)
    public List<ProdutoDto> listar() {
        return produtos.findByAtivoTrueOrderByNome().stream().map(ProdutoDto::from).toList();
    }

    @Transactional(readOnly = true)
    public List<MovimentoDto> movimentos(Long id) {
        return movimentos.findByProdutoIdOrderById(id).stream().map(MovimentoDto::from).toList();
    }

    static void conferirQuantidade(Produto p, BigDecimal quantidade) {
        if (p.getUnidade() == Unidade.UN && quantidade.stripTrailingZeros().scale() > 0) {
            throw new RegraDeNegocioException(p.getNome() + " é vendido por unidade: use quantidade inteira");
        }
    }

    private Produto travar(Long id) {
        return produtos.findByIdForUpdate(id).filter(Produto::isAtivo)
                .orElseThrow(() -> new NaoEncontradoException("Produto " + id + " não encontrado"));
    }

    private void aplicar(Produto p, ProdutoRequest r) {
        p.atualizar(r.nome().trim(), r.codigoBarras(), r.codigoBalanca(), r.preco(), r.estoqueMinimo());
    }

    private void validar(ProdutoRequest r, Long proprio) {
        if (r.codigoBarras() != null && EtiquetaBalanca.parece(r.codigoBarras())) {
            throw new RegraDeNegocioException("Códigos de 13 dígitos iniciados em 2 são reservados para a balança");
        }
        if (r.codigoBalanca() != null && r.unidade() != Unidade.KG) {
            throw new RegraDeNegocioException("Só produto vendido por KG tem código de balança");
        }
        if (r.codigoBarras() != null && produtos.findByCodigoBarras(r.codigoBarras())
                .filter(o -> !o.getId().equals(proprio)).isPresent()) {
            throw new RegraDeNegocioException("Já existe produto com o código de barras " + r.codigoBarras());
        }
        if (r.codigoBalanca() != null && produtos.findByCodigoBalanca(r.codigoBalanca())
                .filter(o -> !o.getId().equals(proprio)).isPresent()) {
            throw new RegraDeNegocioException("Já existe produto com o código de balança " + r.codigoBalanca());
        }
    }
}
