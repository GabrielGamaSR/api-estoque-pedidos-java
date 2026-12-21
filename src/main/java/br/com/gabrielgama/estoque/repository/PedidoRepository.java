package br.com.gabrielgama.estoque.repository;

import br.com.gabrielgama.estoque.domain.Pedido;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PedidoRepository extends JpaRepository<Pedido, Long> {
}
