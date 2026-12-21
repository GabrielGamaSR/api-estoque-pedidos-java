package br.com.gabrielgama.estoque.controller;

import br.com.gabrielgama.estoque.dto.PedidoRequest;
import br.com.gabrielgama.estoque.dto.PedidoResponse;
import br.com.gabrielgama.estoque.dto.StatusPedidoRequest;
import br.com.gabrielgama.estoque.service.PedidoService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.net.URI;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/pedidos")
@Tag(name = "Pedidos", description = "Criação de pedidos com baixa de estoque e fluxo de status")
public class PedidoController {

    private final PedidoService service;

    public PedidoController(PedidoService service) {
        this.service = service;
    }

    @PostMapping
    @Operation(summary = "Cria pedido, baixa o estoque e calcula o total no servidor (requer JWT)")
    @SecurityRequirement(name = "bearerAuth")
    public ResponseEntity<PedidoResponse> criar(@Valid @RequestBody PedidoRequest request) {
        PedidoResponse criado = service.criar(request);
        return ResponseEntity.created(URI.create("/api/pedidos/" + criado.id())).body(criado);
    }

    @GetMapping
    @Operation(summary = "Lista pedidos, mais recentes primeiro (público)")
    public Page<PedidoResponse> listar(
            @PageableDefault(size = 20, sort = "criadoEm", direction = Sort.Direction.DESC) Pageable pageable) {
        return service.listar(pageable);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Detalha um pedido com itens (público)")
    public PedidoResponse detalhar(@PathVariable Long id) {
        return service.detalhar(id);
    }

    @PatchMapping("/{id}/status")
    @Operation(summary = "Atualiza o status do pedido; cancelar devolve o estoque (requer JWT)")
    @SecurityRequirement(name = "bearerAuth")
    public PedidoResponse atualizarStatus(
            @PathVariable Long id, @Valid @RequestBody StatusPedidoRequest request) {
        return service.atualizarStatus(id, request.status());
    }
}
