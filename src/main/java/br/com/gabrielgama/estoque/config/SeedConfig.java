package br.com.gabrielgama.estoque.config;

import br.com.gabrielgama.estoque.domain.Produto;
import br.com.gabrielgama.estoque.repository.ProdutoRepository;
import java.math.BigDecimal;
import java.util.List;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;

/** Produtos de exemplo para a demo em dev; não roda nos testes nem no perfil postgres. */
@Configuration
@Profile("dev")
public class SeedConfig {

    @Bean
    CommandLineRunner seedProdutos(ProdutoRepository repository) {
        return args -> {
            if (repository.count() > 0) {
                return;
            }
            repository.saveAll(List.of(
                    new Produto("Camiseta básica branca", "Camisetas", new BigDecimal("49.90"), 40),
                    new Produto("Camiseta estampada preta", "Camisetas", new BigDecimal("59.90"), 30),
                    new Produto("Calça jeans skinny azul", "Calças", new BigDecimal("149.90"), 18),
                    new Produto("Calça de sarja bege", "Calças", new BigDecimal("129.90"), 22),
                    new Produto("Vestido floral midi", "Vestidos", new BigDecimal("119.90"), 15),
                    new Produto("Jaqueta jeans azul", "Jaquetas", new BigDecimal("199.90"), 12),
                    new Produto("Moletom com capuz cinza", "Moletons", new BigDecimal("139.90"), 20),
                    new Produto("Boné aba curva preto", "Acessórios", new BigDecimal("39.90"), 50)));
        };
    }
}
