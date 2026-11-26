package br.com.mercadinho.repository;

import br.com.mercadinho.domain.MovimentoEstoque;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface MovimentoEstoqueRepository extends JpaRepository<MovimentoEstoque, Long> {
    List<MovimentoEstoque> findByProdutoIdOrderById(Long produtoId);
}
