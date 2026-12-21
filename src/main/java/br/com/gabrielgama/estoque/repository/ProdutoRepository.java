package br.com.gabrielgama.estoque.repository;

import br.com.gabrielgama.estoque.domain.Produto;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ProdutoRepository extends JpaRepository<Produto, Long> {

    Page<Produto> findByAtivoTrue(Pageable pageable);

    Page<Produto> findByAtivoTrueAndNomeContainingIgnoreCase(String nome, Pageable pageable);

    Page<Produto> findByAtivoTrueAndCategoriaIgnoreCase(String categoria, Pageable pageable);

    Page<Produto> findByAtivoTrueAndNomeContainingIgnoreCaseAndCategoriaIgnoreCase(
            String nome, String categoria, Pageable pageable);
}
