package br.com.gabrielgama.estoque.controller;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

/**
 * Integração de ponta a ponta (H2 + Flyway): login JWT, escrita protegida,
 * leitura pública, fluxo produto → pedido → baixa de estoque e OpenAPI.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class AuthIntegracaoTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    private String login() throws Exception {
        String corpo = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"admin\",\"password\":\"admin123\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.tipo").value("Bearer"))
                .andReturn().getResponse().getContentAsString();
        return objectMapper.readTree(corpo).get("token").asText();
    }

    @Test
    void loginComSenhaErradaRetorna401() throws Exception {
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"admin\",\"password\":\"errada\"}"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401));
    }

    @Test
    void escritaSemTokenRetorna401ELeituraContinuaPublica() throws Exception {
        mockMvc.perform(post("/api/produtos")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nome\":\"X\",\"categoria\":\"Y\",\"preco\":10,\"estoque\":1}"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401));

        mockMvc.perform(post("/api/pedidos")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"itens\":[{\"produtoId\":1,\"quantidade\":1}]}"))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(delete("/api/produtos/1"))
                .andExpect(status().isUnauthorized());

        // Token inválido também não escreve.
        mockMvc.perform(post("/api/produtos")
                        .header("Authorization", "Bearer token-invalido")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nome\":\"X\",\"categoria\":\"Y\",\"preco\":10,\"estoque\":1}"))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(get("/api/produtos"))
                .andExpect(status().isOk());
    }

    @Test
    void fluxoCompletoLoginProdutoPedidoBaixaEstoque() throws Exception {
        String token = login();

        String produto = mockMvc.perform(post("/api/produtos")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nome\":\"Produto integração\",\"categoria\":\"Teste\","
                                + "\"preco\":25.00,\"estoque\":10}"))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        long produtoId = objectMapper.readTree(produto).get("id").asLong();

        mockMvc.perform(post("/api/pedidos")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"itens\":[{\"produtoId\":" + produtoId + ",\"quantidade\":3}]}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.total").value(75.00));

        mockMvc.perform(get("/api/produtos/" + produtoId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estoque").value(7));
    }

    @Test
    void seedDoFlywayCarregaProdutosDeExemplo() throws Exception {
        String corpo = mockMvc.perform(get("/api/produtos").param("size", "50"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        int total = objectMapper.readTree(corpo).get("totalElements").asInt();
        assertTrue(total >= 8, "esperava os 8 produtos do seed, veio " + total);
    }

    @Test
    void openApiEDocumentacaoAcessiveis() throws Exception {
        String corpo = mockMvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        assertTrue(corpo.contains("bearerAuth"));
        assertTrue(corpo.contains("/api/auth/login"));
        assertEquals(true, corpo.contains("/api/produtos"));
    }
}
