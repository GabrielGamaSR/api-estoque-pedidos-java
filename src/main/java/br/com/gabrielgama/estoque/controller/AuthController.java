package br.com.gabrielgama.estoque.controller;

import br.com.gabrielgama.estoque.dto.ErroResponse;
import br.com.gabrielgama.estoque.dto.LoginRequest;
import br.com.gabrielgama.estoque.dto.LoginResponse;
import br.com.gabrielgama.estoque.security.JwtService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
@Tag(name = "Autenticação", description = "Login do admin e emissão do token JWT")
public class AuthController {

    private final UserDetailsService userDetailsService;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    public AuthController(
            UserDetailsService userDetailsService,
            PasswordEncoder passwordEncoder,
            JwtService jwtService) {
        this.userDetailsService = userDetailsService;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
    }

    @PostMapping("/login")
    @Operation(summary = "Faz login e retorna o token JWT para as rotas de escrita")
    public ResponseEntity<?> login(@Valid @RequestBody LoginRequest request) {
        try {
            var usuario = userDetailsService.loadUserByUsername(request.username());
            if (!passwordEncoder.matches(request.password(), usuario.getPassword())) {
                return credenciaisInvalidas();
            }
            String token = jwtService.gerarToken(usuario.getUsername());
            return ResponseEntity.ok(
                    new LoginResponse(token, "Bearer", jwtService.validadeEmSegundos()));
        } catch (UsernameNotFoundException e) {
            return credenciaisInvalidas();
        }
    }

    private ResponseEntity<ErroResponse> credenciaisInvalidas() {
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                .body(ErroResponse.de(401, "Unauthorized", "Usuário ou senha inválidos"));
    }
}
