package br.com.mercadinho.domain;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "caixa")
public class Caixa {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private StatusCaixa status = StatusCaixa.ABERTO;

    /** TRUE enquanto aberto, NULL depois: a restrição de unicidade garante um único caixa aberto. */
    private Boolean abertoUnico = Boolean.TRUE;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal valorAbertura;

    @Column(nullable = false)
    private String operador;

    @Column(nullable = false)
    private Instant abertoEm = Instant.now();

    private Instant fechadoEm;

    @Column(precision = 12, scale = 2)
    private BigDecimal valorContado;

    protected Caixa() {
    }

    public Caixa(BigDecimal valorAbertura, String operador) {
        this.valorAbertura = valorAbertura;
        this.operador = operador;
    }

    public void fechar(BigDecimal valorContado) {
        this.status = StatusCaixa.FECHADO;
        this.abertoUnico = null;
        this.valorContado = valorContado;
        this.fechadoEm = Instant.now();
    }

    public Long getId() { return id; }
    public StatusCaixa getStatus() { return status; }
    public BigDecimal getValorAbertura() { return valorAbertura; }
    public String getOperador() { return operador; }
    public Instant getAbertoEm() { return abertoEm; }
    public Instant getFechadoEm() { return fechadoEm; }
    public BigDecimal getValorContado() { return valorContado; }
}
