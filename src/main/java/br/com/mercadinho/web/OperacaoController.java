package br.com.mercadinho.web;

import br.com.mercadinho.dto.Dtos.*;
import br.com.mercadinho.service.CaixaService;
import br.com.mercadinho.service.RelatorioService;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.security.Principal;
import java.time.LocalDate;

@RestController
@RequestMapping("/api")
public class OperacaoController {

    private final CaixaService caixa;
    private final RelatorioService relatorios;

    public OperacaoController(CaixaService caixa, RelatorioService relatorios) {
        this.caixa = caixa;
        this.relatorios = relatorios;
    }

    @PostMapping("/caixa/abrir")
    @ResponseStatus(HttpStatus.CREATED)
    public CaixaDto abrir(@Valid @RequestBody AbrirCaixaRequest r, Principal usuario) {
        return caixa.abrir(r.valorAbertura(), usuario.getName());
    }

    /** 204 quando o caixa está fechado. */
    @GetMapping("/caixa/atual")
    public ResponseEntity<CaixaDto> atual() {
        return caixa.atual().map(ResponseEntity::ok).orElseGet(() -> ResponseEntity.noContent().build());
    }

    @PostMapping("/caixa/fechar")
    public CaixaDto fechar(@Valid @RequestBody FecharCaixaRequest r) {
        return caixa.fechar(r.valorContado());
    }

    @GetMapping("/relatorios/vendas")
    public RelatorioDto vendas(@RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate de,
                               @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate ate) {
        return relatorios.vendas(de, ate);
    }
}
