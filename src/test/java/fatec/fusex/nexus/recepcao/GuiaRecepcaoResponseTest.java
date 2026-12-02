package fatec.fusex.nexus.recepcao;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;
import java.time.LocalDateTime;

import org.junit.jupiter.api.Test;

import fatec.fusex.nexus.beneficiario.Beneficiario;
import fatec.fusex.nexus.dependente.Dependente;
import fatec.fusex.nexus.dependente.TipoDependente;
import fatec.fusex.nexus.guia.Guia;
import fatec.fusex.nexus.ocs.Ocs;
import fatec.fusex.nexus.preGuia.PreGuia;
import fatec.fusex.nexus.preGuia.PreGuiaStatus;
import fatec.fusex.nexus.recepcao.dto.GuiaRecepcaoResponse;

/**
 * Linha da busca de Guias da recepcao: beneficiario e Prec CP sao do titular; o paciente e o dependente quando
 * a Guia e de dependente.
 */
class GuiaRecepcaoResponseTest {

    @Test
    void guiaDeDependente_trazOPacienteDependenteEMantemOTitular() {
        GuiaRecepcaoResponse r = GuiaRecepcaoResponse.de(guia(dependente()));

        assertThat(r.beneficiarioNome()).isEqualTo("Marta Souza Lima");
        assertThat(r.precCp()).isEqualTo("45810020001");
        assertThat(r.pacienteNome()).isEqualTo("Miguel Souza Lima");
        assertThat(r.pacientePrecCp()).isEqualTo("45810020002");
        assertThat(r.pacienteDependente()).isTrue();
        assertThat(r.numero()).isEqualTo("202610801");
        assertThat(r.ocsNome()).isEqualTo("Hospital Exemplo");
        assertThat(r.validadeAte()).isEqualTo(LocalDate.of(2026, 11, 30));
    }

    @Test
    void guiaDoTitular_pacienteEOProprioTitular() {
        GuiaRecepcaoResponse r = GuiaRecepcaoResponse.de(guia(null));

        assertThat(r.beneficiarioNome()).isEqualTo("Marta Souza Lima");
        assertThat(r.pacienteNome()).isEqualTo("Marta Souza Lima");
        assertThat(r.pacientePrecCp()).isEqualTo("45810020001");
        assertThat(r.pacienteDependente()).isFalse();
    }

    @Test
    void construtorAntigoDaT6_pacienteEOTitular() {
        GuiaRecepcaoResponse r = new GuiaRecepcaoResponse(
                1L, "202610701", "Antonio Carlos Ferreira", "45872213300",
                "Hospital Exemplo", LocalDate.of(2026, 12, 22));

        assertThat(r.pacienteNome()).isEqualTo("Antonio Carlos Ferreira");
        assertThat(r.pacientePrecCp()).isEqualTo("45872213300");
        assertThat(r.pacienteDependente()).isFalse();
    }

    private static Dependente dependente() {
        Dependente d = new Dependente();
        d.setNome("Miguel Souza Lima");
        d.setCpf("39053344705");
        d.setPrecCp("45810020002");
        d.setDataNascimento(LocalDate.of(2018, 5, 10));
        d.setTipo(TipoDependente.MENOR_TITULAR);
        return d;
    }

    private static Guia guia(Dependente dependente) {
        Beneficiario titular = new Beneficiario();
        titular.setNome("Marta Souza Lima");
        titular.setPrecCp("45810020001");

        Ocs ocs = new Ocs();
        ocs.setNome("Hospital Exemplo");

        PreGuia preGuia = new PreGuia();
        preGuia.setBeneficiario(titular);
        preGuia.setDependente(dependente);
        preGuia.setOcs(ocs);
        preGuia.setStatus(PreGuiaStatus.CONCLUIDA);

        Guia guia = new Guia();
        guia.setIdGuia(7L);
        guia.setNumero("202610801");
        guia.setPreGuia(preGuia);
        guia.setDataInsercao(LocalDateTime.of(2026, 10, 22, 9, 0));
        guia.setDataValidadeAte(LocalDate.of(2026, 11, 30));
        return guia;
    }
}
