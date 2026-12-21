package br.com.gabrielgama.estoque.controller;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import br.com.gabrielgama.estoque.domain.Produto;
import br.com.gabrielgama.estoque.repository.PedidoRepository;
import br.com.gabrielgama.estoque.repository.ProdutoRepository;
import com.fasterxml.jackson.databind.JsonNode;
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
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class PedidoControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private WebApplicationContext contexto;

    @Autowired
    private ProdutoRepository produtoRepository;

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
        produtoRepository.deleteAll();
    }

    private Produto salvar(String nome, String preco, int estoque) {
        return produtoRepository.save(new Produto(nome, "Teste", new BigDecimal(preco), estoque));
    }

    private long criarPedido(String jsonItens) throws Exception {
        String corpo = mockMvc.perform(post("/api/pedidos")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"itens\":" + jsonItens + "}"))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        JsonNode json = objectMapper.readTree(corpo);
        return json.get("id").asLong();
    }

    @Test
    void criarPedidoBaixaEstoqueECalculaTotalNoServidor() throws Exception {
        Produto camiseta = salvar("Camiseta", "50.00", 10);
        Produto bone = salvar("Boné", "40.00", 5);

        mockMvc.perform(post("/api/pedidos")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"itens":[{"produtoId":%d,"quantidade":2},{"produtoId":%d,"quantidade":1}]}
                                """.formatted(camiseta.getId(), bone.getId())))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("RECEBIDO"))
                .andExpect(jsonPath("$.total").value(140.00))
                .andExpect(jsonPath("$.itens.length()").value(2));

        assertEquals(8, produtoRepository.findById(camiseta.getId()).orElseThrow().getEstoque());
        assertEquals(4, produtoRepository.findById(bone.getId()).orElseThrow().getEstoque());
    }

    @Test
    void produtoRepetidoNoPedidoSomaQuantidades() throws Exception {
        Produto camiseta = salvar("Camiseta", "50.00", 10);

        mockMvc.perform(post("/api/pedidos")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"itens":[{"produtoId":%d,"quantidade":1},{"produtoId":%d,"quantidade":2}]}
                                """.formatted(camiseta.getId(), camiseta.getId())))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.itens.length()").value(1))
                .andExpect(jsonPath("$.itens[0].quantidade").value(3))
                .andExpect(jsonPath("$.total").value(150.00));
    }

    @Test
    void estoqueInsuficienteRetorna409ENaoBaixaNada() throws Exception {
        Produto camiseta = salvar("Camiseta", "50.00", 2);

        mockMvc.perform(post("/api/pedidos")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"itens":[{"produtoId":%d,"quantidade":3}]}
                                """.formatted(camiseta.getId())))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.mensagem").value(
                        "Estoque insuficiente para 'Camiseta': disponível 2, solicitado 3"));

        assertEquals(2, produtoRepository.findById(camiseta.getId()).orElseThrow().getEstoque());
    }

    @Test
    void pedidoSemItensRetorna400() throws Exception {
        mockMvc.perform(post("/api/pedidos")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"itens\":[]}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.campos.itens").exists());
    }

    @Test
    void pedidoComProdutoInexistenteRetorna404() throws Exception {
        mockMvc.perform(post("/api/pedidos")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"itens\":[{\"produtoId\":999999,\"quantidade\":1}]}"))
                .andExpect(status().isNotFound());
    }

    @Test
    void cancelarPedidoDevolveEstoque() throws Exception {
        Produto camiseta = salvar("Camiseta", "50.00", 10);
        long pedidoId = criarPedido("[{\"produtoId\":" + camiseta.getId() + ",\"quantidade\":4}]");
        assertEquals(6, produtoRepository.findById(camiseta.getId()).orElseThrow().getEstoque());

        mockMvc.perform(patch("/api/pedidos/" + pedidoId + "/status")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"CANCELADO\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CANCELADO"));

        assertEquals(10, produtoRepository.findById(camiseta.getId()).orElseThrow().getEstoque());
    }

    @Test
    void fluxoDeStatusValidoETransicaoInvalidaRetorna409() throws Exception {
        Produto camiseta = salvar("Camiseta", "50.00", 10);
        long pedidoId = criarPedido("[{\"produtoId\":" + camiseta.getId() + ",\"quantidade\":1}]");

        // RECEBIDO -> ENVIADO pula etapa: proibido.
        mockMvc.perform(patch("/api/pedidos/" + pedidoId + "/status")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"ENVIADO\"}"))
                .andExpect(status().isConflict());

        mockMvc.perform(patch("/api/pedidos/" + pedidoId + "/status")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"CONFIRMADO\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CONFIRMADO"));

        mockMvc.perform(patch("/api/pedidos/" + pedidoId + "/status")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"ENVIADO\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ENVIADO"));

        // ENVIADO é terminal: não cancela nem devolve estoque.
        mockMvc.perform(patch("/api/pedidos/" + pedidoId + "/status")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"CANCELADO\"}"))
                .andExpect(status().isConflict());
        assertEquals(9, produtoRepository.findById(camiseta.getId()).orElseThrow().getEstoque());
    }

    @Test
    void listarEDetalharPedidos() throws Exception {
        Produto camiseta = salvar("Camiseta", "50.00", 10);
        long pedidoId = criarPedido("[{\"produtoId\":" + camiseta.getId() + ",\"quantidade\":1}]");

        mockMvc.perform(get("/api/pedidos"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1));

        mockMvc.perform(get("/api/pedidos/" + pedidoId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.itens[0].nomeProduto").value("Camiseta"))
                .andExpect(jsonPath("$.criadoEm").exists());

        mockMvc.perform(get("/api/pedidos/999999"))
                .andExpect(status().isNotFound());
    }
}
