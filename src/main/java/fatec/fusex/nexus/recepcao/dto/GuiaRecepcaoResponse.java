package fatec.fusex.nexus.recepcao.dto;

import java.time.LocalDate;

import fatec.fusex.nexus.guia.Guia;
import fatec.fusex.nexus.preGuia.PacienteDaPreGuia;
import fatec.fusex.nexus.preGuia.PreGuia;

/**
 * Linha da busca de Guias da recepcao (T6-BE1).
 * beneficiarioNome e precCp sao sempre do titular; pacienteNome e pacientePrecCp sao de quem faz o exame
 * (o dependente, quando existe) e pacienteDependente diz se o paciente e um dependente.
 */
public record GuiaRecepcaoResponse(
        Long guiaId,
        String numero,
        String beneficiarioNome,
        String precCp,
        String ocsNome,
        LocalDate validadeAte,
        String pacienteNome,
        String pacientePrecCp,
        boolean pacienteDependente) {

    /** Forma da T6-BE1, sem os campos do paciente: o paciente e o proprio titular. */
    public GuiaRecepcaoResponse(Long guiaId, String numero, String beneficiarioNome, String precCp,
                                String ocsNome, LocalDate validadeAte) {
        this(guiaId, numero, beneficiarioNome, precCp, ocsNome, validadeAte, beneficiarioNome, precCp, false);
    }

    public static GuiaRecepcaoResponse de(Guia guia) {
        PreGuia preGuia = guia.getPreGuia();
        return new GuiaRecepcaoResponse(
                guia.getIdGuia(),
                guia.getNumero(),
                preGuia.getBeneficiario().getNome(),
                preGuia.getBeneficiario().getPrecCp(),
                preGuia.getOcs().getNome(),
                guia.getDataValidadeAte(),
                PacienteDaPreGuia.nome(preGuia),
                PacienteDaPreGuia.precCp(preGuia),
                preGuia.getDependente() != null);
    }
}