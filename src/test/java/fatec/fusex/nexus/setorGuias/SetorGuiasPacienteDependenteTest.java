package fatec.fusex.nexus.setorGuias;

import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDate;
import java.time.LocalDateTime;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import fatec.fusex.nexus.beneficiario.Beneficiario;
import fatec.fusex.nexus.beneficiario.BeneficiarioRepository;
import fatec.fusex.nexus.dependente.Dependente;
import fatec.fusex.nexus.dependente.DependenteRepository;
import fatec.fusex.nexus.dependente.TipoDependente;
import fatec.fusex.nexus.ocs.Ocs;
import fatec.fusex.nexus.ocs.OcsRepository;
import fatec.fusex.nexus.ocs.OcsTipo;
import fatec.fusex.nexus.preGuia.PreGuia;
import fatec.fusex.nexus.preGuia.PreGuiaRepository;
import fatec.fusex.nexus.preGuia.PreGuiaStatus;
import fatec.fusex.nexus.usuario.PerfilUsuario;
import fatec.fusex.nexus.usuario.Usuario;
import fatec.fusex.nexus.usuario.UsuarioRepository;

/**
 * Pre-guia de dependente vista pelo Setor de Guias: o detalhe e a fila mostram o dependente (paciente), e nao so o
 * titular, e a busca da fila acha pelo nome e pelo Prec CP do dependente.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
@ActiveProfiles("test")
class SetorGuiasPacienteDependenteTest {

    private static final String HEADER = "X-Usuario-Login";
    private static final String SETOR = "setor.guias";

    private final MockMvc mockMvc;
    private final PreGuiaRepository preGuiaRepository;
    private final BeneficiarioRepository beneficiarioRepository;
    private final DependenteRepository dependenteRepository;
    private final OcsRepository ocsRepository;
    private final UsuarioRepository usuarioRepository;

    private Ocs ocs;
    private Beneficiario titular;
    private Dependente miguel;

    SetorGuiasPacienteDependenteTest(
            MockMvc mockMvc,
            PreGuiaRepository preGuiaRepository,
            BeneficiarioRepository beneficiarioRepository,
            DependenteRepository dependenteRepository,
            OcsRepository ocsRepository,
            UsuarioRepository usuarioRepository) {
        this.mockMvc = mockMvc;
        this.preGuiaRepository = preGuiaRepository;
        this.beneficiarioRepository = beneficiarioRepository;
        this.dependenteRepository = dependenteRepository;
        this.ocsRepository = ocsRepository;
        this.usuarioRepository = usuarioRepository;
    }

    @BeforeEach
    void setUp() {
        novoUsuario(SETOR, PerfilUsuario.SETOR_GUIAS);

        ocs = new Ocs();
        ocs.setNome("Laboratorio Exemplo");
        ocs.setContratoNum("CTR-901");
        ocs.setTipo(OcsTipo.OCS);
        ocs = ocsRepository.save(ocs);

        titular = new Beneficiario();
        titular.setUsuario(novoUsuario("52998224725", PerfilUsuario.BENEFICIARIO));
        titular.setNome("Marta Souza Lima");
        titular.setPrecCp("45810020001");
        titular.setDataNascimento(LocalDate.of(1990, 1, 1));
        titular.setTelefone("11987654321");
        titular = beneficiarioRepository.save(titular);

        miguel = new Dependente();
        miguel.setTitular(titular);
        miguel.setNome("Miguel Souza Lima");
        miguel.setCpf("39053344705");
        miguel.setPrecCp("45810020002");
        miguel.setDataNascimento(LocalDate.now().minusYears(8));
        miguel.setVinculo("Filho");
        miguel.setTipo(TipoDependente.MENOR_TITULAR);
        miguel = dependenteRepository.save(miguel);
    }

    @Test
    @DisplayName("detalhe de pre-guia de dependente: traz os dados do dependente e mantem os do titular")
    void detalheComDependente() throws Exception {
        PreGuia pg = criarPreGuia(miguel);

        mockMvc.perform(get("/setor-guias/pre-guias/" + pg.getIdPreGuia()).header(HEADER, SETOR))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.beneficiario.nome").value("Marta Souza Lima"))
                .andExpect(jsonPath("$.beneficiario.precCp").value("45810020001"))
                .andExpect(jsonPath("$.dependente.nome").value("Miguel Souza Lima"))
                .andExpect(jsonPath("$.dependente.cpf").value("39053344705"))
                .andExpect(jsonPath("$.dependente.precCp").value("45810020002"))
                .andExpect(jsonPath("$.dependente.faixaEtaria").value("Menor de 18"))
                .andExpect(jsonPath("$.dependente.vinculo").value("Filho"))
                .andExpect(jsonPath("$.dependente.tipo").value("MENOR_TITULAR"));
    }

    @Test
    @DisplayName("detalhe de pre-guia do titular: dependente vem nulo")
    void detalheSemDependente() throws Exception {
        PreGuia pg = criarPreGuia(null);

        mockMvc.perform(get("/setor-guias/pre-guias/" + pg.getIdPreGuia()).header(HEADER, SETOR))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.beneficiario.nome").value("Marta Souza Lima"))
                .andExpect(jsonPath("$.dependente").value(nullValue()));
    }

    @Test
    @DisplayName("fila: pre-guia de dependente mostra o paciente; a do titular mostra o proprio titular")
    void filaMostraPaciente() throws Exception {
        PreGuia doDependente = criarPreGuia(miguel);
        PreGuia doTitular = criarPreGuia(null);

        mockMvc.perform(get("/setor-guias/pre-guias").header(HEADER, SETOR))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.total").value(2))
                .andExpect(jsonPath("$.itens[?(@.id==" + doDependente.getIdPreGuia() + ")].beneficiarioNome")
                        .value("Marta Souza Lima"))
                .andExpect(jsonPath("$.itens[?(@.id==" + doDependente.getIdPreGuia() + ")].pacienteNome")
                        .value("Miguel Souza Lima"))
                .andExpect(jsonPath("$.itens[?(@.id==" + doDependente.getIdPreGuia() + ")].pacienteDependente")
                        .value(true))
                .andExpect(jsonPath("$.itens[?(@.id==" + doTitular.getIdPreGuia() + ")].pacienteNome")
                        .value("Marta Souza Lima"))
                .andExpect(jsonPath("$.itens[?(@.id==" + doTitular.getIdPreGuia() + ")].pacienteDependente")
                        .value(false));
    }

    @Test
    @DisplayName("fila: a busca pelo nome do dependente acha a pre-guia dele (e nao some a do titular sem busca)")
    void buscaPeloNomeDoDependente() throws Exception {
        PreGuia doDependente = criarPreGuia(miguel);
        criarPreGuia(null);

        mockMvc.perform(get("/setor-guias/pre-guias").param("busca", "miguel").header(HEADER, SETOR))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.total").value(1))
                .andExpect(jsonPath("$.itens", hasSize(1)))
                .andExpect(jsonPath("$.itens[0].id").value(doDependente.getIdPreGuia().intValue()));
    }

    @Test
    @DisplayName("fila: a busca pelo Prec CP do dependente acha a pre-guia dele")
    void buscaPeloPrecCpDoDependente() throws Exception {
        PreGuia doDependente = criarPreGuia(miguel);
        criarPreGuia(null);

        mockMvc.perform(get("/setor-guias/pre-guias").param("busca", "45810020002").header(HEADER, SETOR))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.total").value(1))
                .andExpect(jsonPath("$.itens[0].id").value(doDependente.getIdPreGuia().intValue()));
    }

    @Test
    @DisplayName("fila: a busca pelo nome do titular continua achando as pre-guias do titular e as dos dependentes dele")
    void buscaPeloNomeDoTitular() throws Exception {
        criarPreGuia(miguel);
        criarPreGuia(null);

        mockMvc.perform(get("/setor-guias/pre-guias").param("busca", "marta").header(HEADER, SETOR))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.total").value(2));
    }

    // ---------- auxiliares ----------

    private Usuario novoUsuario(String login, PerfilUsuario perfil) {
        Usuario u = new Usuario();
        u.setLogin(login);
        u.setSenhaHash("hash");
        u.setPerfil(perfil);
        u.setAtivo(true);
        return usuarioRepository.save(u);
    }

    private PreGuia criarPreGuia(Dependente dependente) {
        PreGuia pg = new PreGuia();
        pg.setBeneficiario(titular);
        pg.setDependente(dependente);
        pg.setOcs(ocs);
        pg.setStatus(PreGuiaStatus.PENDENTE);
        pg.setDataCriacao(LocalDateTime.now());
        return preGuiaRepository.save(pg);
    }
}
