package fatec.fusex.nexus.setorGuias.dto;

import java.time.LocalDateTime;

import fatec.fusex.nexus.preGuia.PacienteDaPreGuia;
import fatec.fusex.nexus.preGuia.PreGuia;


public record FilaPreGuiaItemResponse(
        Long id,
        String numero,
        String beneficiarioNome,
        String pacienteNome,
        boolean pacienteDependente,
        String ocsNome,
        String origem,
        LocalDateTime dataCriacao,
        String status) {

    public static FilaPreGuiaItemResponse de(PreGuia p) {
        String origem = p.getMedicoFusex() != null ? "MEDICO" : "BENEFICIARIO";
        return new FilaPreGuiaItemResponse(
                p.getIdPreGuia(),
                String.format("%04d", p.getIdPreGuia()),
                p.getBeneficiario().getNome(),
                PacienteDaPreGuia.nome(p),
                p.getDependente() != null,
                p.getOcs().getNome(),
                origem,
                p.getDataCriacao(),
                p.getStatus().name());
    }
}