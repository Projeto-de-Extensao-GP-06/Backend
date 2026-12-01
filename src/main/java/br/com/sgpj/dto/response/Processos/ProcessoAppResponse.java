package br.com.sgpj.dto.response.Processos;

import br.com.sgpj.entity.Processo.FaseProcesso;
import br.com.sgpj.entity.Processo.Prioridade;
import br.com.sgpj.entity.Processo.SiglaTribunal;
import br.com.sgpj.entity.Processo.StatusProcesso;

import java.time.LocalDateTime;
import java.util.List;

public record ProcessoAppResponse(
        Long id,
        Long usuarioResponsavelId,
        String usuarioResponsavelNome,
        Long clienteId,
        String clientNomeRazaoSocial,
        String parteContraria,
        String descricaoCaso,
        String obervacao,
        Prioridade prioridade,
        FaseProcesso faseProcesso,
        LocalDateTime ultimaAtualizacao,
        LocalDateTime dataHoraInicio,
        StatusProcesso status,
        LocalDateTime dataAudiencia,
        LocalDateTime encerradoSuspensoEm,
        Long encerradoSuspensoPorUsuarioId,
        String encerradoSuspensoPorUsuarioNome,
        Integer motivoStatusId,
        String motivoStatusNome,
        String justificativa,
        SiglaTribunal siglaTribunal,
        Double valorCausa,
        ProcessoApiResponse processoApi,
        List<HistoricoProcessoResponse> historicoProcessoResponses
) {
}
