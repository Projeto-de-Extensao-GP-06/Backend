package br.com.sgpj.mapper;

import br.com.sgpj.dto.request.ProcessoAppCriacaoRequest;
import br.com.sgpj.dto.request.ProcessoAppUpdateRequest;
import br.com.sgpj.dto.response.Processos.*;
import br.com.sgpj.entity.Processo.HistoricoProcesso;
import br.com.sgpj.entity.Processo.ProcessoApp;
import br.com.sgpj.entity.Processo.StatusProcesso;

import java.time.LocalDateTime;
import java.util.List;

public class ProcessoAppMapper {

    private ProcessoAppMapper() {
    }

    public static ProcessoApp toCreateEntity(ProcessoAppCriacaoRequest processoAppCriacaoRequest) {

        ProcessoApp entidade = new ProcessoApp();
        entidade.setParteContraria(normalizarTextoOpcional(processoAppCriacaoRequest.parteContraria()));
        entidade.setDescricaoCaso(processoAppCriacaoRequest.descricaoCaso());
        entidade.setUltimaAtualizacao(LocalDateTime.now());
        entidade.setDataHoraInicio(LocalDateTime.now());
        entidade.setStatus(StatusProcesso.ATIVO);
        entidade.setDataAudiencia(processoAppCriacaoRequest.dataAudiencia());
        entidade.setValorCausa(processoAppCriacaoRequest.valorCausa());
        entidade.setObservacao(processoAppCriacaoRequest.observacao());

        return entidade;
    }

    public static ProcessoApp toUpdateEntity(ProcessoAppUpdateRequest processoAppUpdateRequest) {

        ProcessoApp entidade = new ProcessoApp();

        entidade.setParteContraria(normalizarTextoOpcional(processoAppUpdateRequest.parteContraria()));
        entidade.setDescricaoCaso(processoAppUpdateRequest.descricaoCaso());
        entidade.setObservacao(processoAppUpdateRequest.observacao());
        entidade.setUltimaAtualizacao(LocalDateTime.now());
        entidade.setStatus(processoAppUpdateRequest.status());
        entidade.setDataAudiencia(processoAppUpdateRequest.dataAudiencia());
        entidade.setValorCausa(processoAppUpdateRequest.valorCausa());
        entidade.setJustificativa(processoAppUpdateRequest.justificativa());

        return entidade;
    }

    private static String normalizarTextoOpcional(String valor) {
        if (valor == null || valor.isBlank()) {
            return null;
        }
        return valor.trim();
    }

    public static ProcessoAppCreateResponse toCreateResponse(ProcessoApp processoApp) {
        boolean sincronizado = processoApp != null && processoApp.getProcessoApi() != null && processoApp.getProcessoApi().getClasseProcessual() != null;
        String cnj = processoApp != null && processoApp.getProcessoApi() != null ? processoApp.getProcessoApi().getNumeroCnj() : null;
        return toCreateResponse(processoApp, sincronizado, cnj);
    }

    public static ProcessoAppCreateResponse toCreateResponse(ProcessoApp processoApp, boolean sincronizado, String cnj) {
        if (processoApp == null) {
            return null;
        }

        String numProc = cnj;
        if (numProc == null && processoApp.getProcessoApi() != null) {
            numProc = processoApp.getProcessoApi().getNumeroCnj();
        }

        return new ProcessoAppCreateResponse(
                processoApp.getId(),
                processoApp.getUsuarioResponsavel() != null ? processoApp.getUsuarioResponsavel().getId() : null,
                processoApp.getUsuarioResponsavel() != null ? processoApp.getUsuarioResponsavel().getNome() : null,
                processoApp.getCliente() != null ? processoApp.getCliente().getId() : null,
                processoApp.getCliente() != null ? processoApp.getCliente().getNomeRazaoSocial() : null,
                processoApp.getParteContraria(),
                processoApp.getDescricaoCaso(),
                processoApp.getObservacao(),
                processoApp.getPrioridade() != null ? processoApp.getPrioridade() : null,
                processoApp.getFaseProcesso() != null ? processoApp.getFaseProcesso() : null,
                processoApp.getUltimaAtualizacao(),
                processoApp.getDataHoraInicio(),
                processoApp.getStatus(),
                processoApp.getDataAudiencia(),
                processoApp.getEncerradoSuspensoEm(),
                processoApp.getEncerradoSuspensoPorUsuario() != null ? processoApp.getEncerradoSuspensoPorUsuario().getId() : null,
                processoApp.getEncerradoSuspensoPorUsuario() != null ? processoApp.getEncerradoSuspensoPorUsuario().getNome() : null,
                processoApp.getMotivoStatus() != null ? processoApp.getMotivoStatus().getId() : null,
                processoApp.getMotivoStatus() != null ? processoApp.getMotivoStatus().getNome() : null,
                processoApp.getJustificativa(),
                processoApp.getSiglaTribunal() != null ? processoApp.getSiglaTribunal() : null,
                processoApp.getValorCausa(),
                ProcessoApiMapper.toCreateResponse(processoApp.getProcessoApi()),
                numProc,
                sincronizado
        );
    }

    public static ProcessoAppUpdateResponse toUpdateResponse(ProcessoApp processoApp) {
        if (processoApp == null) {
            return null;
        }

        return new ProcessoAppUpdateResponse(
                processoApp.getId(),
                processoApp.getUsuarioResponsavel() != null ? processoApp.getUsuarioResponsavel().getId() : null,
                processoApp.getUsuarioResponsavel() != null ? processoApp.getUsuarioResponsavel().getNome() : null,
                processoApp.getCliente() != null ? processoApp.getCliente().getId() : null,
                processoApp.getCliente() != null ? processoApp.getCliente().getNomeRazaoSocial() : null,
                processoApp.getParteContraria(),
                processoApp.getDescricaoCaso(),
                processoApp.getObservacao(),
                processoApp.getPrioridade() != null ? processoApp.getPrioridade() : null,
                processoApp.getFaseProcesso() != null ? processoApp.getFaseProcesso() : null,
                processoApp.getUltimaAtualizacao(),
                processoApp.getDataHoraInicio(),
                processoApp.getStatus(),
                processoApp.getDataAudiencia(),
                processoApp.getEncerradoSuspensoEm(),
                processoApp.getEncerradoSuspensoPorUsuario() != null ? processoApp.getEncerradoSuspensoPorUsuario().getId() : null,
                processoApp.getEncerradoSuspensoPorUsuario() != null ? processoApp.getEncerradoSuspensoPorUsuario().getNome() : null,
                processoApp.getMotivoStatus() != null ? processoApp.getMotivoStatus().getId() : null,
                processoApp.getMotivoStatus() != null ? processoApp.getMotivoStatus().getNome() : null,
                processoApp.getJustificativa(),
                processoApp.getSiglaTribunal() != null ? processoApp.getSiglaTribunal() : null,
                processoApp.getProcessoApi() != null ? processoApp.getProcessoApi() : null,
                processoApp.getValorCausa()
        );
    }



    public static ProcessoAppMiniResponse toMiniResponse(ProcessoApp processoApp){
        if (processoApp == null) {
            return null;
        }

        return new ProcessoAppMiniResponse(
                processoApp.getId(),
                processoApp.getCliente() != null ? processoApp.getCliente().getId() : null,
                processoApp.getCliente() != null ? processoApp.getCliente().getNomeRazaoSocial() : null,
                processoApp.getPrioridade() != null ? processoApp.getPrioridade() : null,
                processoApp.getFaseProcesso() != null ? processoApp.getFaseProcesso() : null,
                processoApp.getStatus(),
                processoApp.getDataAudiencia(),
                processoApp.getSiglaTribunal() != null ? processoApp.getSiglaTribunal() : null,
                processoApp.getProcessoApi() != null ? processoApp.getProcessoApi().getNumeroCnj() : null
        );
    }


    public static ProcessoAppResponse toResponse(ProcessoApp processoApp, List<HistoricoProcessoResponse> historicoProcesso){

              return new ProcessoAppResponse(
                      processoApp.getId(),
                      processoApp.getUsuarioResponsavel() != null ? processoApp.getUsuarioResponsavel().getId() : null,
                      processoApp.getUsuarioResponsavel() != null ? processoApp.getUsuarioResponsavel().getNome() : null,
                      processoApp.getCliente() != null ? processoApp.getCliente().getId() : null,
                      processoApp.getCliente() != null ? processoApp.getCliente().getNomeRazaoSocial() : null,
                      processoApp.getParteContraria(),
                      processoApp.getDescricaoCaso(),
                      processoApp.getObservacao(),
                      processoApp.getPrioridade() != null ? processoApp.getPrioridade() : null,
                      processoApp.getFaseProcesso() != null ? processoApp.getFaseProcesso() : null,
                      processoApp.getUltimaAtualizacao(),
                      processoApp.getDataHoraInicio(),
                      processoApp.getStatus(),
                      processoApp.getDataAudiencia(),
                      processoApp.getEncerradoSuspensoEm(),
                      processoApp.getEncerradoSuspensoPorUsuario() != null ? processoApp.getEncerradoSuspensoPorUsuario().getId() : null,
                      processoApp.getEncerradoSuspensoPorUsuario() != null ? processoApp.getEncerradoSuspensoPorUsuario().getNome() : null,
                      processoApp.getMotivoStatus() != null ? processoApp.getMotivoStatus().getId() : null,
                      processoApp.getMotivoStatus() != null ? processoApp.getMotivoStatus().getNome() : null,
                      processoApp.getJustificativa(),
                      processoApp.getSiglaTribunal() != null ? processoApp.getSiglaTribunal() : null,
                      processoApp.getValorCausa(),
                      processoApp.getProcessoApi() != null ? ProcessoApiMapper.toResponse(processoApp.getProcessoApi()) : null,
                      historicoProcesso
              );

    }
}
