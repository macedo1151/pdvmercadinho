package br.com.mercadinho.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.List;

@ConfigurationProperties("pdv.seguranca")
public record SegurancaProperties(List<Usuario> usuarios) {

    public record Usuario(String login, String senha, Perfil perfil) {
    }
}
