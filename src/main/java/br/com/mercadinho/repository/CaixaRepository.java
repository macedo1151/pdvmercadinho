package br.com.mercadinho.repository;

import br.com.mercadinho.domain.Caixa;
import br.com.mercadinho.domain.StatusCaixa;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface CaixaRepository extends JpaRepository<Caixa, Long> {

    Optional<Caixa> findFirstByStatus(StatusCaixa status);

    /** Trava exclusiva: usada para fechar o caixa. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select c from Caixa c where c.status = :status")
    Optional<Caixa> findByStatusForUpdate(@Param("status") StatusCaixa status);

    /** Trava compartilhada: abrir ou finalizar venda não pode acontecer durante o fechamento. */
    @Lock(LockModeType.PESSIMISTIC_READ)
    @Query("select c from Caixa c where c.status = :status")
    Optional<Caixa> findByStatusForShare(@Param("status") StatusCaixa status);
}
