package br.com.gabrielgama.estoque.controller;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import br.com.gabrielgama.estoque.domain.Produto;
import br.com.gabrielgama.estoque.repository.PedidoRepository;
import br.com.gabrielgama.estoque.repository.ProdutoRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.math.BigDecimal;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class ProdutoControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private WebApplicationContext contexto;

    @Autowired
    private ProdutoRepository repository;

    @Autowired
    private PedidoRepository pedidoRepository;

    @Autowired
    private ObjectMapper objectMapper;

    // Escrita exige JWT: faz login como admin (credenciais padrão de dev) e
    // passa a enviar o token em todas as requisições deste teste. Também limpa
    // os produtos de exemplo do Flyway para as contagens partirem do zero
    // (o rollback da transação restaura o seed ao fim de cada teste).
    @BeforeEach
    void autenticarELimpar() throws Exception {
        String corpo = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"admin\",\"password\":\"admin123\"}"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        String token = objectMapper.readTree(corpo).get("token").asText();
        mockMvc = MockMvcBuilders.webAppContextSetup(contexto)
                .apply(springSecurity())
                .defaultRequest(get("/").header("Authorization", "Bearer " + token))
                .build();
        pedidoRepository.deleteAll();
        repository.deleteAll();
    }

    private Produto salvar(String nome, String categoria, String preco, int estoque) {
        return repository.save(new Produto(nome, categoria, new BigDecimal(preco), estoque));
    }

    @Test
    void criarProdutoRetorna201ComLocation() throws Exception {
        mockMvc.perform(post("/api/produtos")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"nome":"Camiseta básica","categoria":"Camisetas","preco":49.90,"estoque":10}
                                """))
                .andExpect(status().isCreated())
                .andExpect(header().exists("Location"))
                .andExpect(jsonPath("$.nome").value("Camiseta básica"))
                .andExpect(jsonPath("$.preco").value(49.90))
                .andExpect(jsonPath("$.ativo").value(true));
    }

    @Test
    void criarProdutoInvalidoRetorna400ComCampos() throws Exception {
        mockMvc.perform(post("/api/produtos")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"nome":"","categoria":"","preco":-1,"estoque":-5}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.campos.nome").exists())
                .andExpect(jsonPath("$.campos.preco").exists())
                .andExpect(jsonPath("$.campos.estoque").exists());
    }

    @Test
    void detalharProdutoInexistenteRetorna404Padronizado() throws Exception {
        mockMvc.perform(get("/api/produtos/999999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.mensagem").value("Produto 999999 não encontrado"));
    }

    @Test
    void atualizarProdutoAlteraDados() throws Exception {
        Produto produto = salvar("Camiseta", "Camisetas", "49.90", 10);

        mockMvc.perform(put("/api/produtos/" + produto.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"nome":"Camiseta premium","categoria":"Camisetas","preco":79.90,"estoque":7}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nome").value("Camiseta premium"))
                .andExpect(jsonPath("$.estoque").value(7));
    }

    @Test
    void excluirProdutoDesativaESomeDaListagem() throws Exception {
        Produto produto = salvar("Boné preto", "Acessórios", "39.90", 5);

        mockMvc.perform(delete("/api/produtos/" + produto.getId()))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/produtos/" + produto.getId()))
                .andExpect(status().isNotFound());
        mockMvc.perform(get("/api/produtos"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(0));
    }

    @Test
    void listarComBuscaCategoriaEPaginacao() throws Exception {
        salvar("Camiseta branca", "Camisetas", "49.90", 10);
        salvar("Camiseta preta", "Camisetas", "59.90", 10);
        salvar("Calça jeans", "Calças", "149.90", 10);

        mockMvc.perform(get("/api/produtos").param("busca", "camiseta"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(2));

        mockMvc.perform(get("/api/produtos").param("categoria", "calças"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].nome").value("Calça jeans"));

        MvcResult pagina = mockMvc.perform(get("/api/produtos").param("size", "2").param("page", "1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(3))
                .andExpect(jsonPath("$.totalPages").value(2))
                .andReturn();
        int itensNaPagina = objectMapper.readTree(pagina.getResponse().getContentAsString())
                .get("content").size();
        org.junit.jupiter.api.Assertions.assertEquals(1, itensNaPagina);
    }

    @Test
    void healthRespondeUp() throws Exception {
        mockMvc.perform(get("/actuator/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"));
    }
}
