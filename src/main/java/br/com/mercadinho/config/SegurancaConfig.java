package br.com.mercadinho.config;

import jakarta.servlet.http.HttpServletResponse;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.provisioning.InMemoryUserDetailsManager;
import org.springframework.security.web.SecurityFilterChain;

import java.io.IOException;

/**
 * HTTP Basic sem sessão. A tela abre sem login; a API exige credenciais. Não há token CSRF: o
 * {@link OrigemFilter} recusa escritas iniciadas por outro site.
 */
@Configuration
@EnableWebSecurity
@EnableConfigurationProperties(SegurancaProperties.class)
public class SegurancaConfig {

    @Bean
    SecurityFilterChain filtros(HttpSecurity http) throws Exception {
        String operador = Perfil.OPERADOR.name();
        String gerente = Perfil.GERENTE.name();
        http
                .csrf(AbstractHttpConfigurer::disable)
                .formLogin(AbstractHttpConfigurer::disable)
                .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                // pedidos de escrita vindos de outro site são recusados (o navegador reenvia o Basic sozinho)
                .addFilterBefore(new OrigemFilter(), org.springframework.security.web.authentication.www.BasicAuthenticationFilter.class)
                .httpBasic(b -> b.authenticationEntryPoint((req, res, e) -> {
                    res.setHeader("WWW-Authenticate", "Basic realm=\"PDV Mercadinho\"");
                    problema(res, 401, "Unauthorized", "Informe usuário e senha válidos");
                }))
                .exceptionHandling(e -> e.accessDeniedHandler((req, res, ex) ->
                        problema(res, 403, "Forbidden", "Seu perfil não tem permissão para esta operação")))
                .authorizeHttpRequests(a -> a
                        .requestMatchers("/swagger", "/swagger-ui/**", "/v3/api-docs/**", "/error").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/produtos").hasAnyRole(operador, gerente)
                        .requestMatchers("/api/produtos/**").hasRole(gerente)
                        .requestMatchers("/api/vendas/**", "/api/caixa/**").hasAnyRole(operador, gerente)
                        .requestMatchers("/api/relatorios/**").hasRole(gerente)
                        .requestMatchers("/api/**").denyAll()
                        .anyRequest().permitAll());
        return http.build();
    }

    @Bean
    PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    UserDetailsService usuarios(SegurancaProperties props, PasswordEncoder encoder) {
        if (props.usuarios() == null || props.usuarios().isEmpty()) {
            throw new IllegalStateException("Configure ao menos um usuário em pdv.seguranca.usuarios");
        }
        UserDetails[] detalhes = props.usuarios().stream()
                .map(u -> User.withUsername(u.login()).password(encoder.encode(u.senha()))
                        .roles(u.perfil().name()).build())
                .toArray(UserDetails[]::new);
        return new InMemoryUserDetailsManager(detalhes);
    }

    private static void problema(HttpServletResponse res, int status, String titulo, String detalhe) throws IOException {
        res.setStatus(status);
        res.setContentType(MediaType.APPLICATION_PROBLEM_JSON_VALUE);
        res.setCharacterEncoding("UTF-8");
        res.getWriter().write("{\"type\":\"about:blank\",\"title\":\"" + titulo + "\",\"status\":" + status
                + ",\"detail\":\"" + detalhe + "\"}");
    }
}
