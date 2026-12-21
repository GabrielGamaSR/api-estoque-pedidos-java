package br.com.gabrielgama.estoque.service;

public class EstoqueInsuficienteException extends RuntimeException {

    public EstoqueInsuficienteException(String nomeProduto, int disponivel, int solicitado) {
        super("Estoque insuficiente para '" + nomeProduto + "': disponível " + disponivel
                + ", solicitado " + solicitado);
    }
}
