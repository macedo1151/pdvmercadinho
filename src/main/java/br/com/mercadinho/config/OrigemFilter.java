package br.com.mercadinho.config;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.Set;

/**
 * Proteção contra CSRF sem token: os navegadores atuais informam em {@code Sec-Fetch-Site} de onde partiu o
 * pedido. Escrita iniciada por outro site é recusada. Clientes fora do navegador não enviam o cabeçalho.
 */
class OrigemFilter extends OncePerRequestFilter {

    private static final Set<String> LEITURA = Set.of("GET", "HEAD", "OPTIONS");

    @Override
    protected void doFilterInternal(HttpServletRequest req, HttpServletResponse res, FilterChain chain)
            throws ServletException, IOException {
        String origem = req.getHeader("Sec-Fetch-Site");
        if (!LEITURA.contains(req.getMethod()) && ("cross-site".equals(origem) || "same-site".equals(origem))) {
            res.sendError(HttpServletResponse.SC_FORBIDDEN, "Origem não permitida");
            return;
        }
        chain.doFilter(req, res);
    }
}
