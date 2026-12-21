package br.com.gabrielgama.estoque.service;

import br.com.gabrielgama.estoque.domain.Produto;
import br.com.gabrielgama.estoque.dto.ProdutoRequest;
import br.com.gabrielgama.estoque.dto.ProdutoResponse;
import br.com.gabrielgama.estoque.repository.ProdutoRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ProdutoService {

    private final ProdutoRepository repository;

    public ProdutoService(ProdutoRepository repository) {
        this.repository = repository;
    }

    @Transactional
    public ProdutoResponse criar(ProdutoRequest request) {
        Produto produto = new Produto(
                request.nome().trim(), request.categoria().trim(), request.preco(), request.estoque());
        return ProdutoResponse.de(repository.save(produto));
    }

    @Transactional(readOnly = true)
    public Page<ProdutoResponse> listar(String busca, String categoria, Pageable pageable) {
        boolean temBusca = busca != null && !busca.isBlank();
        boolean temCategoria = categoria != null && !categoria.isBlank();
        Page<Produto> pagina;
        if (temBusca && temCategoria) {
            pagina = repository.findByAtivoTrueAndNomeContainingIgnoreCaseAndCategoriaIgnoreCase(
                    busca.trim(), categoria.trim(), pageable);
        } else if (temBusca) {
            pagina = repository.findByAtivoTrueAndNomeContainingIgnoreCase(busca.trim(), pageable);
        } else if (temCategoria) {
            pagina = repository.findByAtivoTrueAndCategoriaIgnoreCase(categoria.trim(), pageable);
        } else {
            pagina = repository.findByAtivoTrue(pageable);
        }
        return pagina.map(ProdutoResponse::de);
    }

    @Transactional(readOnly = true)
    public ProdutoResponse detalhar(Long id) {
        return ProdutoResponse.de(buscarAtivo(id));
    }

    @Transactional
    public ProdutoResponse atualizar(Long id, ProdutoRequest request) {
        Produto produto = buscarAtivo(id);
        produto.atualizar(
                request.nome().trim(), request.categoria().trim(), request.preco(), request.estoque());
        return ProdutoResponse.de(produto);
    }

    @Transactional
    public void desativar(Long id) {
        // Exclusão lógica: o produto sai do catálogo, mas pedidos antigos continuam íntegros.
        buscarAtivo(id).desativar();
    }

    Produto buscarAtivo(Long id) {
        return repository.findById(id)
                .filter(Produto::isAtivo)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Produto " + id + " não encontrado"));
    }
}
