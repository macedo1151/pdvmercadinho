package br.com.mercadinho;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.util.Base64;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class SegurancaTest {

    @Autowired MockMvc mvc;

    @Test
    void semCredenciaisDevolve401() throws Exception {
        mvc.perform(get("/api/produtos")).andExpect(status().isUnauthorized());
    }

    @Test
    void operadorVendeMasNaoAdministra() throws Exception {
        mvc.perform(como("operador", get("/api/produtos"))).andExpect(status().isOk());
        mvc.perform(como("operador", post("/api/produtos")).contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isForbidden());
        mvc.perform(como("operador", get("/api/relatorios/vendas?de=2026-01-01&ate=2026-01-31")))
                .andExpect(status().isForbidden());
    }

    @Test
    void gerenteAcessaRelatorioEValidacaoDevolve400() throws Exception {
        mvc.perform(como("gerente", get("/api/relatorios/vendas?de=2026-01-01&ate=2026-01-31"))).andExpect(status().isOk());
        mvc.perform(como("gerente", post("/api/produtos")).contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void escritaVindaDeOutroSiteEhRecusada() throws Exception {
        mvc.perform(como("operador", post("/api/vendas")).header("Sec-Fetch-Site", "cross-site"))
                .andExpect(status().isForbidden());
    }

    private static MockHttpServletRequestBuilder como(String usuario, MockHttpServletRequestBuilder req) {
        String token = Base64.getEncoder().encodeToString((usuario + ":" + usuario + "123").getBytes());
        return req.header(HttpHeaders.AUTHORIZATION, "Basic " + token);
    }
}
