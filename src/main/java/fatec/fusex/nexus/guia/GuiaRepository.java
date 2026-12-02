package fatec.fusex.nexus.guia;

import java.util.List;
import java.util.Optional;

import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import fatec.fusex.nexus.assinaturaGuia.AssinaturaGuiaPapel;
import fatec.fusex.nexus.preGuia.PreGuiaStatus;

/**
 * Acesso as Guias, incluindo as consultas de Guias pendentes de assinatura e as buscas da recepcao.
 */
public interface GuiaRepository extends JpaRepository<Guia, Long> {

    Optional<Guia> findByPreGuiaIdPreGuia(Long idPreGuia);

    /** Guias do beneficiario (dono da pre-guia), da mais recente para a mais antiga (T18-BE1). */
    List<Guia> findByPreGuiaBeneficiarioUsuarioIdOrderByDataInsercaoDescIdGuiaDesc(Long usuarioId);

    List<Guia> findByPreGuiaDependenteResponsavelIdUsuarioOrderByDataInsercaoDescIdGuiaDesc(Long responsavelId);

    List<Guia> findByPreGuiaDependenteUsuarioIdUsuarioOrderByDataInsercaoDescIdGuiaDesc(Long usuarioId);

    /** Guias enviadas a uma OCS (com data de envio), da envio mais recente para a mais antiga (T19-BE1). */
    List<Guia> findByPreGuiaOcsIdOcsAndDataEnvioIsNotNullOrderByDataEnvioDescIdGuiaDesc(Long idOcs);

    /** Guia enviada a uma OCS, buscada por id. Vazio se a guia nao for dessa OCS ou nao foi enviada (T19-BE2). */
    Optional<Guia> findByIdGuiaAndPreGuiaOcsIdOcsAndDataEnvioIsNotNull(Long idGuia, Long idOcs);

    // Recepcao (T6-BE1): o nome e o Prec CP achados podem ser os do titular ou os do dependente (LEFT JOIN: Guia de titular nao tem dependente)
    @Query("""
            select g from Guia g
            join fetch g.preGuia pg
            join fetch pg.beneficiario b
            left join fetch pg.dependente d
            join fetch pg.ocs
            where pg.status = :status
              and (lower(b.nome) like lower(concat('%', :termo, '%'))
                   or lower(d.nome) like lower(concat('%', :termo, '%'))
                   or g.numero like concat('%', :termo, '%')
                   or (:precCp is not null and b.precCp like concat('%', :precCp, '%'))
                   or (:precCp is not null and d.precCp like concat('%', :precCp, '%')))
            order by g.dataInsercao asc, g.idGuia asc
            """)
    List<Guia> buscarConcluidasParaRecepcao(@Param("status") PreGuiaStatus status,
                                            @Param("termo") String termo,
                                            @Param("precCp") String precCp,
                                            Pageable pageable);

    @Query("""
            select g from Guia g
            join fetch g.preGuia pg
            join fetch pg.beneficiario b
            where not exists (
                select a.idAssinaturaGuia from AssinaturaGuia a
                where a.guia = g and a.papel = :papel)
            order by g.dataInsercao asc, g.idGuia asc
            """)
    List<Guia> buscarSemAssinatura(@Param("papel") AssinaturaGuiaPapel papel);

    /** Guias sem validade gravada (concluidas antes da T16-BE3): alvo da correcao das Guias antigas. */
    List<Guia> findByDataValidadeAteIsNull();

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select g from Guia g where g.idGuia = :id")
    Optional<Guia> findByIdComLock(@Param("id") Long id);
}