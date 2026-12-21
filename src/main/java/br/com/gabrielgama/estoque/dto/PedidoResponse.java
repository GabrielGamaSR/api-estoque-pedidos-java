package br.com.gabrielgama.estoque.dto;

import br.com.gabrielgama.estoque.domain.ItemPedido;
import br.com.gabrielgama.estoque.domain.Pedido;
import br.com.gabrielgama.estoque.domain.StatusPedido;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public record PedidoResponse(
        Long id,
        StatusPedido status,
        BigDecimal total,
        LocalDateTime criadoEm,
        List<Item> itens) {

    public record Item(
            Long produtoId,
            String nomeProduto,
            int quantidade,
            BigDecimal precoUnitario,
            BigDecimal subtotal) {

        static Item de(ItemPedido item) {
            return new Item(
                    item.getProduto().getId(),
                    item.getProduto().getNome(),
                    item.getQuantidade(),
                    item.getPrecoUnitario(),
                    item.getSubtotal());
        }
    }

    public static PedidoResponse de(Pedido pedido) {
        return new PedidoResponse(
                pedido.getId(),
                pedido.getStatus(),
                pedido.getTotal(),
                pedido.getCriadoEm(),
                pedido.getItens().stream().map(Item::de).toList());
    }
}
