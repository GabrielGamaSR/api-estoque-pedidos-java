package br.com.gabrielgama.estoque.dto;

import br.com.gabrielgama.estoque.domain.Produto;
import java.math.BigDecimal;

public record ProdutoResponse(
        Long id,
        String nome,
        String categoria,
        BigDecimal preco,
        int estoque,
        boolean ativo) {

    public static ProdutoResponse de(Produto produto) {
        return new ProdutoResponse(
                produto.getId(),
                produto.getNome(),
                produto.getCategoria(),
                produto.getPreco(),
                produto.getEstoque(),
                produto.isAtivo());
    }
}
