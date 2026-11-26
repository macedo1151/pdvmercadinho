package br.com.mercadinho.web;

import br.com.mercadinho.dto.Dtos.*;
import br.com.mercadinho.service.VendaService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.security.Principal;

@RestController
@RequestMapping("/api/vendas")
public class VendaController {

    private final VendaService service;

    public VendaController(VendaService service) {
        this.service = service;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public VendaDto abrir(Principal usuario) {
        return service.abrir(usuario.getName());
    }

    /** 204 quando não há venda em andamento. */
    @GetMapping("/atual")
    public ResponseEntity<VendaDto> atual() {
        return service.atual().map(ResponseEntity::ok).orElseGet(() -> ResponseEntity.noContent().build());
    }

    @PostMapping("/{id}/itens")
    @ResponseStatus(HttpStatus.CREATED)
    public VendaDto adicionar(@PathVariable Long id, @Valid @RequestBody ItemRequest r) {
        return service.adicionarItem(id, r);
    }

    @DeleteMapping("/{id}/itens/{itemId}")
    public VendaDto cancelarItem(@PathVariable Long id, @PathVariable Long itemId) {
        return service.cancelarItem(id, itemId);
    }

    @PostMapping("/{id}/cancelar")
    public VendaDto cancelar(@PathVariable Long id) {
        return service.cancelar(id);
    }

    @PostMapping("/{id}/finalizar")
    public VendaDto finalizar(@PathVariable Long id, @Valid @RequestBody FinalizarRequest r) {
        return service.finalizar(id, r);
    }
}
