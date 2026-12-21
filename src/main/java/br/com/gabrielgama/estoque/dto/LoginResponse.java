package br.com.gabrielgama.estoque.dto;

public record LoginResponse(String token, String tipo, long expiraEmSegundos) {
}
