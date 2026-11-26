package br.com.mercadinho.repository;

import br.com.mercadinho.domain.StatusVenda;
import br.com.mercadinho.domain.Venda;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

public interface VendaRepository extends JpaRepository<Venda, Long> {

    Optional<Venda> findFirstByStatus(StatusVenda status);

    List<Venda> findByCaixaIdAndStatus(Long caixaId, StatusVenda status);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select v from Venda v where v.id = :id")
    Optional<Venda> findByIdForUpdate(@Param("id") Long id);

    @Query("select v from Venda v where v.status = :status and v.encerradaEm >= :de and v.encerradaEm < :ate")
    List<Venda> encerradasNoPeriodo(@Param("status") StatusVenda status,
                                    @Param("de") Instant de, @Param("ate") Instant ate);
}
