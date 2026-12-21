package br.com.gabrielgama.estoque.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import java.util.List;

public record PedidoRequest(
        @NotEmpty(message = "pedido deve ter pelo menos um item")
        @Valid
        List<Item> itens) {

    public record Item(
            @NotNull(message = "produtoId é obrigatório")
            Long produtoId,

            @NotNull(message = "quantidade é obrigatória")
            @Min(value = 1, message = "quantidade deve ser pelo menos 1")
            Integer quantidade) {
    }
}
