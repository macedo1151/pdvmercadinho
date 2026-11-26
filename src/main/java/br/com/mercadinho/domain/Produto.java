package br.com.mercadinho.domain;

import jakarta.persistence.*;
import java.math.BigDecimal;

@Entity
@Table(name = "produto")
public class Produto {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String nome;

    @Column(unique = true, length = 14)
    private String codigoBarras;

    @Column(unique = true, length = 5)
    private String codigoBalanca;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 2)
    private Unidade unidade;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal preco;

    @Column(nullable = false, precision = 14, scale = 3)
    private BigDecimal estoqueAtual = BigDecimal.ZERO;

    @Column(nullable = false, precision = 14, scale = 3)
    private BigDecimal estoqueMinimo = BigDecimal.ZERO;

    @Column(nullable = false)
    private boolean ativo = true;

    @Version
    private long versao;

    protected Produto() {
    }

    public Produto(Unidade unidade) {
        this.unidade = unidade;
    }

    public void atualizar(String nome, String codigoBarras, String codigoBalanca, BigDecimal preco,
                          BigDecimal estoqueMinimo) {
        this.nome = nome;
        this.codigoBarras = codigoBarras;
        this.codigoBalanca = codigoBalanca;
        this.preco = Money.of(preco);
        this.estoqueMinimo = estoqueMinimo;
    }

    public void repor(BigDecimal quantidade) { estoqueAtual = estoqueAtual.add(quantidade); }
    public void baixar(BigDecimal quantidade) { estoqueAtual = estoqueAtual.subtract(quantidade); }
    public void desativar() { ativo = false; }
    public boolean abaixoDoMinimo() { return estoqueAtual.compareTo(estoqueMinimo) <= 0; }

    public Long getId() { return id; }
    public String getNome() { return nome; }
    public String getCodigoBarras() { return codigoBarras; }
    public String getCodigoBalanca() { return codigoBalanca; }
    public Unidade getUnidade() { return unidade; }
    public BigDecimal getPreco() { return preco; }
    public BigDecimal getEstoqueAtual() { return estoqueAtual; }
    public BigDecimal getEstoqueMinimo() { return estoqueMinimo; }
    public boolean isAtivo() { return ativo; }
}
