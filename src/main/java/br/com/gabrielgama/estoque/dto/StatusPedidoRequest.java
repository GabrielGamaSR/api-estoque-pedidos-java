package br.com.gabrielgama.estoque.dto;

import br.com.gabrielgama.estoque.domain.StatusPedido;
import jakarta.validation.constraints.NotNull;

public record StatusPedidoRequest(
        @NotNull(message = "status é obrigatório")
        StatusPedido status) {
}
