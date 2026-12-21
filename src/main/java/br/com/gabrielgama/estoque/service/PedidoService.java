package br.com.gabrielgama.estoque.service;

import br.com.gabrielgama.estoque.domain.ItemPedido;
import br.com.gabrielgama.estoque.domain.Pedido;
import br.com.gabrielgama.estoque.domain.Produto;
import br.com.gabrielgama.estoque.domain.StatusPedido;
import br.com.gabrielgama.estoque.dto.PedidoRequest;
import br.com.gabrielgama.estoque.dto.PedidoResponse;
import br.com.gabrielgama.estoque.repository.PedidoRepository;
import java.util.LinkedHashMap;
import java.util.Map;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class PedidoService {

    private final PedidoRepository repository;
    private final ProdutoService produtoService;

    public PedidoService(PedidoRepository repository, ProdutoService produtoService) {
        this.repository = repository;
        this.produtoService = produtoService;
    }

    @Transactional
    public PedidoResponse criar(PedidoRequest request) {
        // Produto repetido no mesmo pedido vira um item só, com as quantidades somadas.
        Map<Long, Integer> quantidades = new LinkedHashMap<>();
        for (PedidoRequest.Item item : request.itens()) {
            quantidades.merge(item.produtoId(), item.quantidade(), Integer::sum);
        }

        Pedido pedido = new Pedido();
        for (Map.Entry<Long, Integer> entrada : quantidades.entrySet()) {
            Produto produto = produtoService.buscarAtivo(entrada.getKey());
            int quantidade = entrada.getValue();
            if (produto.getEstoque() < quantidade) {
                throw new EstoqueInsuficienteException(produto.getNome(), produto.getEstoque(), quantidade);
            }
            produto.baixarEstoque(quantidade);
            pedido.adicionarItem(new ItemPedido(produto, quantidade));
        }
        return PedidoResponse.de(repository.save(pedido));
    }

    @Transactional(readOnly = true)
    public Page<PedidoResponse> listar(Pageable pageable) {
        return repository.findAll(pageable).map(PedidoResponse::de);
    }

    @Transactional(readOnly = true)
    public PedidoResponse detalhar(Long id) {
        return PedidoResponse.de(buscar(id));
    }

    @Transactional
    public PedidoResponse atualizarStatus(Long id, StatusPedido novoStatus) {
        Pedido pedido = buscar(id);
        StatusPedido atual = pedido.getStatus();
        if (!transicaoPermitida(atual, novoStatus)) {
            throw new RegraNegocioException(
                    "Não é possível mudar o pedido de " + atual + " para " + novoStatus);
        }
        if (novoStatus == StatusPedido.CANCELADO) {
            pedido.getItens().forEach(item -> item.getProduto().devolverEstoque(item.getQuantidade()));
        }
        pedido.alterarStatus(novoStatus);
        return PedidoResponse.de(pedido);
    }

    private boolean transicaoPermitida(StatusPedido atual, StatusPedido novo) {
        return switch (atual) {
            case RECEBIDO -> novo == StatusPedido.CONFIRMADO || novo == StatusPedido.CANCELADO;
            case CONFIRMADO -> novo == StatusPedido.ENVIADO || novo == StatusPedido.CANCELADO;
            case ENVIADO, CANCELADO -> false;
        };
    }

    private Pedido buscar(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Pedido " + id + " não encontrado"));
    }
}
