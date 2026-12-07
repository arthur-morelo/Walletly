package com.proint.walletly.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.stereotype.Repository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.proint.walletly.model.Transacao;
import java.util.List;

import java.util.List;

@Repository
public interface TransacaoRepository extends JpaRepository<Transacao, Long>, JpaSpecificationExecutor<Transacao> {
    @Query("select t from Transacao t join fetch t.conta c join fetch c.instituicao i where c.usuario.id = :usuarioId and (t.extratoHistory is not null or i.nome = 'Importado via OFX') order by t.dataTransacao, t.id")
    List<Transacao> findOfxTransactionsByUserId(@Param("usuarioId") Long usuarioId);

    boolean existsByConta_IdAndOfxFitid(Long contaId, String ofxFitid);
}
