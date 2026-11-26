package br.com.mercadinho.config;

import br.com.mercadinho.domain.Ean13;
import br.com.mercadinho.domain.Unidade;
import br.com.mercadinho.dto.Dtos.ProdutoRequest;
import br.com.mercadinho.repository.ProdutoRepository;
import br.com.mercadinho.service.ProdutoService;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;

/** Produtos fictícios para testar sem cadastrar nada. Só roda com o banco vazio. */
@Component
@ConditionalOnProperty(name = "pdv.seed", havingValue = "true")
public class DadosDemo implements ApplicationRunner {

    private final ProdutoRepository repositorio;
    private final ProdutoService service;

    public DadosDemo(ProdutoRepository repositorio, ProdutoService service) {
        this.repositorio = repositorio;
        this.service = service;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (repositorio.count() > 0) {
            return;
        }
        unidade("789000000001", "Arroz 5 kg", "27.90", 40, 10);
        unidade("789000000002", "Feijão carioca 1 kg", "8.49", 60, 15);
        unidade("789000000003", "Leite integral 1 L", "5.29", 96, 24);
        unidade("789000000004", "Café torrado 500 g", "18.90", 30, 8);
        unidade("789000000005", "Refrigerante 2 L", "9.99", 48, 12);
        unidade("789000000006", "Sabão em pó 800 g", "12.50", 4, 6);
        peso("00001", "Tomate", "7.99", 25);
        peso("00002", "Banana prata", "5.49", 30);
        peso("00003", "Queijo mussarela", "49.90", 8);
    }

    private void unidade(String doze, String nome, String preco, int estoque, int minimo) {
        service.criar(new ProdutoRequest(nome, Ean13.completar(doze), null, Unidade.UN, new BigDecimal(preco),
                BigDecimal.valueOf(minimo), BigDecimal.valueOf(estoque)));
    }

    /** Produto pesado: o código curto no campo de barras permite digitar o peso à mão. */
    private void peso(String balanca, String nome, String preco, int estoque) {
        service.criar(new ProdutoRequest(nome, "000" + balanca, balanca, Unidade.KG, new BigDecimal(preco),
                BigDecimal.valueOf(3), BigDecimal.valueOf(estoque)));
    }
}
