package br.com.gabrielgama.estoque.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.Date;
import javax.crypto.SecretKey;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

/**
 * Emissão e validação dos tokens JWT (HS256).
 *
 * O segredo vem da variável de ambiente JWT_SECRET. O valor padrão abaixo serve
 * apenas para desenvolvimento local e para a demonstração pública; em produção
 * defina JWT_SECRET com um valor próprio e longo (pelo menos 32 caracteres).
 */
@Service
public class JwtService {

    private final SecretKey chave;
    private final Duration validade;

    public JwtService(
            @Value("${app.jwt.secret:${JWT_SECRET:segredo-apenas-para-desenvolvimento-local-troque-em-producao}}")
                    String segredo,
            @Value("${app.jwt.expiracao-minutos:${JWT_EXPIRATION_MINUTES:120}}") long expiracaoMinutos) {
        this.chave = Keys.hmacShaKeyFor(segredo.getBytes(StandardCharsets.UTF_8));
        this.validade = Duration.ofMinutes(expiracaoMinutos);
    }

    public String gerarToken(String username) {
        Instant agora = Instant.now();
        return Jwts.builder()
                .subject(username)
                .claim("role", "ADMIN")
                .issuedAt(Date.from(agora))
                .expiration(Date.from(agora.plus(validade)))
                .signWith(chave)
                .compact();
    }

    /** Retorna o username do token; lança exceção se o token for inválido ou expirado. */
    public String validarEExtrairUsername(String token) {
        Claims claims = Jwts.parser()
                .verifyWith(chave)
                .build()
                .parseSignedClaims(token)
                .getPayload();
        return claims.getSubject();
    }

    public long validadeEmSegundos() {
        return validade.toSeconds();
    }
}
