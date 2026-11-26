package br.com.mercadinho.web;

import br.com.mercadinho.dto.Dtos.*;
import br.com.mercadinho.service.ProdutoService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/produtos")
public class ProdutoController {

    private final ProdutoService service;

    public ProdutoController(ProdutoService service) {
        this.service = service;
    }

    @GetMapping
    public List<ProdutoDto> listar() {
        return service.listar();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ProdutoDto criar(@Valid @RequestBody ProdutoRequest r) {
        return service.criar(r);
    }

    @PutMapping("/{id}")
    public ProdutoDto atualizar(@PathVariable Long id, @Valid @RequestBody ProdutoRequest r) {
        return service.atualizar(id, r);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void desativar(@PathVariable Long id) {
        service.desativar(id);
    }

    @PostMapping("/{id}/entrada")
    public ProdutoDto entrada(@PathVariable Long id, @Valid @RequestBody EntradaRequest r) {
        return service.entrada(id, r);
    }

    @GetMapping("/{id}/movimentos")
    public List<MovimentoDto> movimentos(@PathVariable Long id) {
        return service.movimentos(id);
    }
}
