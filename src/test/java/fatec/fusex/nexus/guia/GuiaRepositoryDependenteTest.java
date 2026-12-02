package fatec.fusex.nexus.guia;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import jakarta.persistence.EntityManager;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.PageRequest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import fatec.fusex.nexus.beneficiario.Beneficiario;
import fatec.fusex.nexus.dependente.Dependente;
import fatec.fusex.nexus.dependente.TipoDependente;
import fatec.fusex.nexus.ocs.Ocs;
import fatec.fusex.nexus.ocs.OcsTipo;
import fatec.fusex.nexus.preGuia.PreGuia;
import fatec.fusex.nexus.preGuia.PreGuiaStatus;
import fatec.fusex.nexus.usuario.PerfilUsuario;
import fatec.fusex.nexus.usuario.Usuario;

/**
 * Busca de Guias concluidas da recepcao pelo dependente: alem do nome e do Prec CP do titular, a busca acha a Guia de
 * dependente pelo nome e pelo Prec CP dele, e a Guia do titular (sem dependente) continua sendo achada.
 */
@SpringBootTest
@ActiveProfiles("test")
@Transactional
class GuiaRepositoryDependenteTest {

    private static final PageRequest ATE_50 = PageRequest.of(0, 50);
    private static final String PREC_TITULAR = "45810020001";
    private static final String PREC_DEPENDENTE = "45810020002";

    private final GuiaRepository repository;
    private final EntityManager em;

    private Ocs ocs;
    private Beneficiario titular;
    private Dependente miguel;

    GuiaRepositoryDependenteTest(GuiaRepository repository, EntityManager em) {
        this.repository = repository;
        this.em = em;
    }

    @BeforeEach
    void setUp() {
        ocs = new Ocs();
        ocs.setNome("Hospital Exemplo");
        ocs.setTipo(OcsTipo.OCS);
        ocs.setContratoNum("CT-901");
        em.persist(ocs);

        titular = new Beneficiario();
        titular.setUsuario(novoUsuario("52998224725", PerfilUsuario.BENEFICIARIO));
        titular.setNome("Marta Souza Lima");
        titular.setPrecCp(PREC_TITULAR);
        titular.setDataNascimento(LocalDate.of(1990, 1, 1));
        titular.setTelefone("11987654321");
        em.persist(titular);

        miguel = new Dependente();
        miguel.setTitular(titular);
        miguel.setNome("Miguel Souza Lima");
        miguel.setCpf("39053344705");
        miguel.setPrecCp(PREC_DEPENDENTE);
        miguel.setDataNascimento(LocalDate.now().minusYears(8));
        miguel.setVinculo("Filho");
        miguel.setTipo(TipoDependente.MENOR_TITULAR);
        em.persist(miguel);
    }

    @Test
    void buscarConcluidas_porPrecCpDoDependente_achaAGuiaDele() {
        novaGuia("202610801", miguel, LocalDateTime.of(2026, 10, 1, 9, 0));
        em.flush();

        List<Guia> achadas = repository.buscarConcluidasParaRecepcao(
                PreGuiaStatus.CONCLUIDA, PREC_DEPENDENTE, PREC_DEPENDENTE, ATE_50);

        assertThat(achadas).extracting(Guia::getNumero).containsExactly("202610801");
    }

    @Test
    void buscarConcluidas_porPrecCpDoDependente_naoAchaAGuiaDoTitular() {
        novaGuia("202610802", null, LocalDateTime.of(2026, 10, 2, 9, 0));
        em.flush();

        List<Guia> achadas = repository.buscarConcluidasParaRecepcao(
                PreGuiaStatus.CONCLUIDA, PREC_DEPENDENTE, PREC_DEPENDENTE, ATE_50);

        assertThat(achadas).isEmpty();
    }

    @Test
    void buscarConcluidas_porPrecCpDoTitular_continuaAchandoAGuiaDoTitular() {
        novaGuia("202610803", null, LocalDateTime.of(2026, 10, 3, 9, 0));
        novaGuia("202610804", miguel, LocalDateTime.of(2026, 10, 4, 9, 0));
        em.flush();

        List<Guia> achadas = repository.buscarConcluidasParaRecepcao(
                PreGuiaStatus.CONCLUIDA, PREC_TITULAR, PREC_TITULAR, ATE_50);

        assertThat(achadas).extracting(Guia::getNumero).containsExactly("202610803");
    }

    @Test
    void buscarConcluidas_porParteDoPrecCpDaBase_achaGuiasDoTitularEDoDependente() {
        novaGuia("202610805", null, LocalDateTime.of(2026, 10, 5, 9, 0));
        novaGuia("202610806", miguel, LocalDateTime.of(2026, 10, 6, 9, 0));
        em.flush();

        List<Guia> achadas = repository.buscarConcluidasParaRecepcao(
                PreGuiaStatus.CONCLUIDA, "458100200", "458100200", ATE_50);

        assertThat(achadas).extracting(Guia::getNumero).containsExactly("202610805", "202610806");
    }

    @Test
    void buscarConcluidas_porNomeDoDependente_achaAGuiaDele_ignorandoCaixa() {
        novaGuia("202610809", miguel, LocalDateTime.of(2026, 10, 9, 9, 0));
        em.flush();

        List<Guia> achadas = repository.buscarConcluidasParaRecepcao(
                PreGuiaStatus.CONCLUIDA, "MIGUEL souza", null, ATE_50);

        assertThat(achadas).extracting(Guia::getNumero).containsExactly("202610809");
    }

    @Test
    void buscarConcluidas_porNomeDoDependente_naoAchaAGuiaDoTitular() {
        novaGuia("202610810", null, LocalDateTime.of(2026, 10, 10, 9, 0));
        em.flush();

        List<Guia> achadas = repository.buscarConcluidasParaRecepcao(
                PreGuiaStatus.CONCLUIDA, "miguel", null, ATE_50);

        assertThat(achadas).isEmpty();
    }

    @Test
    void buscarConcluidas_porSobrenomeComum_achaAGuiaDoTitularEADoDependente() {
        novaGuia("202610811", null, LocalDateTime.of(2026, 10, 11, 9, 0));
        novaGuia("202610812", miguel, LocalDateTime.of(2026, 10, 12, 9, 0));
        em.flush();

        List<Guia> achadas = repository.buscarConcluidasParaRecepcao(
                PreGuiaStatus.CONCLUIDA, "souza lima", null, ATE_50);

        assertThat(achadas).extracting(Guia::getNumero).containsExactly("202610811", "202610812");
    }

    @Test
    void buscarConcluidas_termoComLetras_continuaAchandoPeloNomeDoTitular() {
        novaGuia("202610807", miguel, LocalDateTime.of(2026, 10, 7, 9, 0));
        em.flush();

        // sem precCp (termo com letras): a busca por nome do titular continua valendo, inclusive nas Guias de dependente
        List<Guia> achadas = repository.buscarConcluidasParaRecepcao(
                PreGuiaStatus.CONCLUIDA, "marta", null, ATE_50);

        assertThat(achadas).extracting(Guia::getNumero).containsExactly("202610807");
    }

    @Test
    void buscarConcluidas_guiaDePreGuiaNaoConcluida_continuaForaDaBusca() {
        novaGuia("202610808", miguel, PreGuiaStatus.PENDENTE, LocalDateTime.of(2026, 10, 8, 9, 0));
        em.flush();

        List<Guia> achadas = repository.buscarConcluidasParaRecepcao(
                PreGuiaStatus.CONCLUIDA, PREC_DEPENDENTE, PREC_DEPENDENTE, ATE_50);

        assertThat(achadas).isEmpty();
    }

    // ---------- auxiliares ----------

    private Usuario novoUsuario(String login, PerfilUsuario perfil) {
        Usuario usuario = new Usuario();
        usuario.setLogin(login);
        usuario.setSenhaHash("hash-de-teste");
        usuario.setPerfil(perfil);
        em.persist(usuario);
        return usuario;
    }

    private void novaGuia(String numero, Dependente dependente, LocalDateTime insercao) {
        novaGuia(numero, dependente, PreGuiaStatus.CONCLUIDA, insercao);
    }

    private void novaGuia(String numero, Dependente dependente, PreGuiaStatus status, LocalDateTime insercao) {
        PreGuia preGuia = new PreGuia();
        preGuia.setBeneficiario(titular);
        preGuia.setDependente(dependente);
        preGuia.setOcs(ocs);
        preGuia.setStatus(status);
        em.persist(preGuia);

        Usuario inseridaPor = novoUsuario("setor-" + numero, PerfilUsuario.SETOR_GUIAS);

        Guia guia = new Guia();
        guia.setPreGuia(preGuia);
        guia.setNumero(numero);
        guia.setArquivoUrl("/arquivos/guia-" + numero + ".pdf");
        guia.setDataInsercao(insercao);
        guia.setUsuario(inseridaPor);
        em.persist(guia);
    }
}
