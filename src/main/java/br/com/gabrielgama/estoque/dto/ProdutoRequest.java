package br.com.gabrielgama.estoque.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;

public record ProdutoRequest(
        @NotBlank(message = "nome é obrigatório")
        @Size(max = 120, message = "nome deve ter no máximo 120 caracteres")
        String nome,

        @NotBlank(message = "categoria é obrigatória")
        @Size(max = 60, message = "categoria deve ter no máximo 60 caracteres")
        String categoria,

        @NotNull(message = "preço é obrigatório")
        @DecimalMin(value = "0.01", message = "preço deve ser maior que zero")
        BigDecimal preco,

        @NotNull(message = "estoque é obrigatório")
        @Min(value = 0, message = "estoque não pode ser negativo")
        Integer estoque) {
}
