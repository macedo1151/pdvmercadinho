package br.com.mercadinho.domain;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "venda")
public class Venda {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    private Caixa caixa;

    @Column(nullable = false)
    private String operador;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private StatusVenda status = StatusVenda.ABERTA;

    /** TRUE enquanto aberta, NULL depois: só existe uma venda em andamento no caixa. */
    private Boolean abertaUnica = Boolean.TRUE;

    @Column(nullable = false)
    private Instant abertaEm = Instant.now();

    private Instant encerradaEm;

    @OneToMany(mappedBy = "venda", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("id")
    private List<ItemVenda> itens = new ArrayList<>();

    @OneToMany(mappedBy = "venda", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("id")
    private List<Pagamento> pagamentos = new ArrayList<>();

    protected Venda() {
    }

    public Venda(Caixa caixa, String operador) {
        this.caixa = caixa;
        this.operador = operador;
    }

    public List<ItemVenda> itensAtivos() {
        return itens.stream().filter(i -> !i.isCancelado()).toList();
    }

    public BigDecimal total() {
        return Money.of(itensAtivos().stream().map(ItemVenda::getTotal).reduce(BigDecimal.ZERO, BigDecimal::add));
    }

    public void finalizar() { encerrar(StatusVenda.FINALIZADA); }
    public void cancelar() { encerrar(StatusVenda.CANCELADA); }

    private void encerrar(StatusVenda novo) {
        status = novo;
        abertaUnica = null;
        encerradaEm = Instant.now();
    }

    public Long getId() { return id; }
    public Caixa getCaixa() { return caixa; }
    public String getOperador() { return operador; }
    public StatusVenda getStatus() { return status; }
    public Instant getAbertaEm() { return abertaEm; }
    public Instant getEncerradaEm() { return encerradaEm; }
    public List<ItemVenda> getItens() { return itens; }
    public List<Pagamento> getPagamentos() { return pagamentos; }
}
