package br.com.sgpj.config.cache;

import br.com.sgpj.dto.request.ClienteAtualizacaoRequest;
import br.com.sgpj.dto.request.ProcessoAppCriacaoRequest;
import br.com.sgpj.dto.request.RenomearCargoRequest;
import br.com.sgpj.dto.request.SolicitacaoAceiteRequest;
import br.com.sgpj.dto.response.CargoResponse;
import br.com.sgpj.dto.response.Cliente.ClienteDetalhesResponse;
import br.com.sgpj.dto.response.FaseProcessoResponse;
import br.com.sgpj.dto.response.PrioridadeResponse;
import br.com.sgpj.dto.response.Processos.ProcessoAppCreateResponse;
import br.com.sgpj.dto.response.Processos.ProcessoAppMiniResponse;
import br.com.sgpj.dto.response.SiglaTribunalResponse;
import br.com.sgpj.dto.response.Solicitacao.SolicitacaoDuvidaListarResponse;
import br.com.sgpj.dto.response.Usuario.UsuarioListarResponse;
import br.com.sgpj.entity.Processo.FaseProcesso;
import br.com.sgpj.entity.Processo.Prioridade;
import br.com.sgpj.entity.Processo.SiglaTribunal;
import br.com.sgpj.entity.Usuario;
import br.com.sgpj.producer.SincronizacaoProcessoProducer;
import br.com.sgpj.repository.DocumentoRepository;
import br.com.sgpj.repository.FaseProcessoRepository;
import br.com.sgpj.repository.PrioridadeRepository;
import br.com.sgpj.repository.ProcessoAppRepository;
import br.com.sgpj.repository.ProcessoDocumentoRepository;
import br.com.sgpj.repository.SiglaTribunalRepository;
import br.com.sgpj.repository.UsuarioRepository;
import br.com.sgpj.security.AuthorizationUtil;
import br.com.sgpj.service.CargoService;
import br.com.sgpj.service.ClienteService;
import br.com.sgpj.service.FaseProcessoService;
import br.com.sgpj.service.PrioridadeService;
import br.com.sgpj.service.ProcessoService;
import br.com.sgpj.service.RegistroHistoricoProcesso;
import br.com.sgpj.service.SiglaTribunalService;
import br.com.sgpj.service.SolicitacaoDuvidaService;
import br.com.sgpj.service.UsuarioService;
import br.com.sgpj.service.useCases.cargo.CreateCargo;
import br.com.sgpj.service.useCases.cargo.DeleteCargo;
import br.com.sgpj.service.useCases.cargo.ReadCargo;
import br.com.sgpj.service.useCases.cargo.UpdateCargo;
import br.com.sgpj.service.useCases.cliente.CreateCliente;
import br.com.sgpj.service.useCases.cliente.DeleteCliente;
import br.com.sgpj.service.useCases.cliente.ReadCliente;
import br.com.sgpj.service.useCases.cliente.UpdateCliente;
import br.com.sgpj.service.useCases.processo.CreateProcesso;
import br.com.sgpj.service.useCases.processo.DeleteProcessoApp;
import br.com.sgpj.service.useCases.processo.DeleteProcessoDocumento;
import br.com.sgpj.service.useCases.processo.ReadProcesso;
import br.com.sgpj.service.useCases.processo.UpdateProcesso;
import br.com.sgpj.service.useCases.solicitacaoDuvida.AceitarSolicitacao;
import br.com.sgpj.service.useCases.solicitacaoDuvida.BuscarCandidatosDuplicidadeSolicitacao;
import br.com.sgpj.service.useCases.solicitacaoDuvida.CreateSolicitacaoDuvida;
import br.com.sgpj.service.useCases.solicitacaoDuvida.FiltrarSolicitacoes;
import br.com.sgpj.service.useCases.solicitacaoDuvida.ListarSolicitacoesPendentes;
import br.com.sgpj.service.useCases.solicitacaoDuvida.NegarSolicitacao;
import br.com.sgpj.service.useCases.solicitacaoDuvida.ReadSolicitacaoDuvida;
import br.com.sgpj.service.useCases.solicitacaoDuvida.SolicitarSincronizacaoSolicitacao;
import br.com.sgpj.service.useCases.usuario.AlterarMinhaSenha;
import br.com.sgpj.service.useCases.usuario.AtualizarMeuPerfil;
import br.com.sgpj.service.useCases.usuario.AutenticarOtp;
import br.com.sgpj.service.useCases.usuario.AutenticarUsuario;
import br.com.sgpj.service.useCases.usuario.CreateUsuario;
import br.com.sgpj.service.useCases.usuario.DefinirNovaSenha;
import br.com.sgpj.service.useCases.usuario.DeleteUsuario;
import br.com.sgpj.service.useCases.usuario.EnviarDefinirSenhaOtp;
import br.com.sgpj.service.useCases.usuario.EnviarRedefinirSenhaOtp;
import br.com.sgpj.service.useCases.usuario.ReadUsuario;
import br.com.sgpj.service.useCases.usuario.ReativarUsuario;
import br.com.sgpj.service.useCases.usuario.UpdateUsuario;
import br.com.sgpj.service.useCases.usuario.ValidarOtp;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mockito;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.cache.Cache;
import org.springframework.cache.CacheManager;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.cache.concurrent.ConcurrentMapCacheManager;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.context.junit.jupiter.SpringExtension;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(SpringExtension.class)
@ContextConfiguration(classes = CatalogoCacheBehaviorTest.TestCacheConfig.class)
@DisplayName("Comportamento do Spring Cache nos Catálogos e Evicções Cruzadas")
class CatalogoCacheBehaviorTest {

    @Configuration
    @EnableCaching
    @Import({
            CacheKeyGenerator.class,
            ProcessoService.class,
            ClienteService.class,
            SolicitacaoDuvidaService.class,
            UsuarioService.class,
            CargoService.class,
            FaseProcessoService.class,
            SiglaTribunalService.class,
            PrioridadeService.class
    })
    static class TestCacheConfig {

        @Bean
        CacheManager cacheManager() {
            return new ConcurrentMapCacheManager(
                    CacheNames.PROCESSOS_LISTAGEM,
                    CacheNames.CLIENTES_LISTAGEM,
                    CacheNames.SOLICITACOES_LISTAGEM,
                    CacheNames.USUARIOS_LISTAGEM,
                    CacheNames.FASES_PROCESSO,
                    CacheNames.SIGLAS_TRIBUNAIS,
                    CacheNames.PRIORIDADES,
                    CacheNames.CARGOS_LISTAGEM
            );
        }

        // ProcessoService dependencies
        @Bean CreateProcesso createProcesso() { return mock(CreateProcesso.class); }
        @Bean UpdateProcesso updateProcesso() { return mock(UpdateProcesso.class); }
        @Bean ReadProcesso readProcesso() { return mock(ReadProcesso.class); }
        @Bean DeleteProcessoApp deleteProcessoApp() { return mock(DeleteProcessoApp.class); }
        @Bean DeleteProcessoDocumento deleteProcessoDocumento() { return mock(DeleteProcessoDocumento.class); }
        @Bean SincronizacaoProcessoProducer sincronizacaoProducer() { return mock(SincronizacaoProcessoProducer.class); }
        @Bean UsuarioRepository usuarioRepository() { return mock(UsuarioRepository.class); }
        @Bean ProcessoAppRepository processoAppRepository() { return mock(ProcessoAppRepository.class); }
        @Bean DocumentoRepository documentoRepository() { return mock(DocumentoRepository.class); }
        @Bean ProcessoDocumentoRepository processoDocumentoRepository() { return mock(ProcessoDocumentoRepository.class); }
        @Bean AuthorizationUtil authorizationUtil() { return mock(AuthorizationUtil.class); }
        @Bean RegistroHistoricoProcesso registroHistorico() { return mock(RegistroHistoricoProcesso.class); }

        // ClienteService dependencies
        @Bean CreateCliente createCliente() { return mock(CreateCliente.class); }
        @Bean ReadCliente readCliente() { return mock(ReadCliente.class); }
        @Bean UpdateCliente updateCliente() { return mock(UpdateCliente.class); }
        @Bean DeleteCliente deleteCliente() { return mock(DeleteCliente.class); }

        // SolicitacaoDuvidaService dependencies
        @Bean CreateSolicitacaoDuvida createSolicitacaoDuvida() { return mock(CreateSolicitacaoDuvida.class); }
        @Bean ListarSolicitacoesPendentes listarSolicitacoesPendentes() { return mock(ListarSolicitacoesPendentes.class); }
        @Bean AceitarSolicitacao aceitarSolicitacao() { return mock(AceitarSolicitacao.class); }
        @Bean NegarSolicitacao negarSolicitacao() { return mock(NegarSolicitacao.class); }
        @Bean ReadSolicitacaoDuvida readSolicitacaoDuvida() { return mock(ReadSolicitacaoDuvida.class); }
        @Bean FiltrarSolicitacoes filtrarSolicitacoes() { return mock(FiltrarSolicitacoes.class); }
        @Bean BuscarCandidatosDuplicidadeSolicitacao buscarDuplicidades() { return mock(BuscarCandidatosDuplicidadeSolicitacao.class); }
        @Bean SolicitarSincronizacaoSolicitacao solicitarSyncSolicitacao() { return mock(SolicitarSincronizacaoSolicitacao.class); }

        // UsuarioService dependencies
        @Bean CreateUsuario createUsuario() { return mock(CreateUsuario.class); }
        @Bean ReadUsuario readUsuario() { return mock(ReadUsuario.class); }
        @Bean UpdateUsuario updateUsuario() { return mock(UpdateUsuario.class); }
        @Bean DeleteUsuario deleteUsuario() { return mock(DeleteUsuario.class); }
        @Bean ReativarUsuario reativarUsuario() { return mock(ReativarUsuario.class); }
        @Bean AtualizarMeuPerfil atualizarMeuPerfil() { return mock(AtualizarMeuPerfil.class); }
        @Bean AutenticarUsuario autenticarUsuario() { return mock(AutenticarUsuario.class); }
        @Bean AutenticarOtp autenticarOtp() { return mock(AutenticarOtp.class); }
        @Bean EnviarRedefinirSenhaOtp enviarRedefinirSenhaOtp() { return mock(EnviarRedefinirSenhaOtp.class); }
        @Bean EnviarDefinirSenhaOtp enviarDefinirSenhaOtp() { return mock(EnviarDefinirSenhaOtp.class); }
        @Bean ValidarOtp validarOtp() { return mock(ValidarOtp.class); }
        @Bean DefinirNovaSenha definirNovaSenha() { return mock(DefinirNovaSenha.class); }
        @Bean AlterarMinhaSenha alterarMinhaSenha() { return mock(AlterarMinhaSenha.class); }

        // CargoService dependencies
        @Bean CreateCargo createCargo() { return mock(CreateCargo.class); }
        @Bean ReadCargo readCargo() { return mock(ReadCargo.class); }
        @Bean UpdateCargo updateCargo() { return mock(UpdateCargo.class); }
        @Bean DeleteCargo deleteCargo() { return mock(DeleteCargo.class); }

        // Catalogos auxiliares
        @Bean FaseProcessoRepository faseProcessoRepository() { return mock(FaseProcessoRepository.class); }
        @Bean SiglaTribunalRepository siglaTribunalRepository() { return mock(SiglaTribunalRepository.class); }
        @Bean PrioridadeRepository prioridadeRepository() { return mock(PrioridadeRepository.class); }
    }

    @Autowired private CacheManager cacheManager;
    @Autowired private ProcessoService processoService;
    @Autowired private ClienteService clienteService;
    @Autowired private SolicitacaoDuvidaService solicitacaoDuvidaService;
    @Autowired private UsuarioService usuarioService;
    @Autowired private CargoService cargoService;
    @Autowired private FaseProcessoService faseProcessoService;
    @Autowired private SiglaTribunalService siglaTribunalService;
    @Autowired private PrioridadeService prioridadeService;

    @Autowired private ReadProcesso readProcesso;
    @Autowired private CreateProcesso createProcesso;
    @Autowired private ReadCliente readCliente;
    @Autowired private UpdateCliente updateCliente;
    @Autowired private ListarSolicitacoesPendentes listarSolicitacoesPendentes;
    @Autowired private FiltrarSolicitacoes filtrarSolicitacoes;
    @Autowired private CreateSolicitacaoDuvida createSolicitacaoDuvida;
    @Autowired private AceitarSolicitacao aceitarSolicitacao;
    @Autowired private ReadUsuario readUsuario;
    @Autowired private UpdateUsuario updateUsuario;
    @Autowired private ReadCargo readCargo;
    @Autowired private UpdateCargo updateCargo;
    @Autowired private FaseProcessoRepository faseProcessoRepository;
    @Autowired private SiglaTribunalRepository siglaTribunalRepository;
    @Autowired private PrioridadeRepository prioridadeRepository;

    @BeforeEach
    void resetarEstado() {
        cacheManager.getCacheNames().forEach(name -> {
            Cache cache = cacheManager.getCache(name);
            if (cache != null) {
                cache.clear();
            }
        });
        Mockito.reset(
                readProcesso, createProcesso,
                readCliente, updateCliente,
                listarSolicitacoesPendentes, filtrarSolicitacoes, createSolicitacaoDuvida, aceitarSolicitacao,
                readUsuario, updateUsuario,
                readCargo, updateCargo,
                faseProcessoRepository, siglaTribunalRepository, prioridadeRepository
        );
    }

    @Test
    @DisplayName("Processos: deve cachear listagem sem query e ignorar cache em buscas textuais")
    void processosDeveCachearSemQueryEIgnorarComQuery() {
        Pageable pageable = PageRequest.of(0, 6);
        Page<ProcessoAppMiniResponse> page = new PageImpl<>(List.of(), pageable, 0);
        when(readProcesso.listarProcessos(pageable, null, "ATIVO", null, null, null, null)).thenReturn(page);
        when(readProcesso.listarProcessos(pageable, "joao", null, null, null, null, null)).thenReturn(page);

        processoService.listarProcessos(pageable, null, "ATIVO", null, null, null, null);
        processoService.listarProcessos(pageable, null, "ativo", null, null, null, null);
        verify(readProcesso, times(1)).listarProcessos(pageable, null, "ATIVO", null, null, null, null);

        processoService.listarProcessos(pageable, "joao", null, null, null, null, null);
        processoService.listarProcessos(pageable, "joao", null, null, null, null, null);
        verify(readProcesso, times(2)).listarProcessos(pageable, "joao", null, null, null, null, null);
    }

    @Test
    @DisplayName("Processos: criarProcesso deve invalidar processos:listagem e clientes:listagem")
    void criarProcessoDeveInvalidarProcessosEClientes() {
        Pageable pageable = PageRequest.of(0, 6);
        when(readProcesso.listarProcessos(pageable, null, null, null, null, null, null))
                .thenReturn(new PageImpl<>(List.of(), pageable, 0));
        when(readCliente.listarTodos(false)).thenReturn(List.of());
        when(createProcesso.criarProcesso(any(), any())).thenReturn(mock(ProcessoAppCreateResponse.class));

        processoService.listarProcessos(pageable, null, null, null, null, null, null);
        clienteService.listarTodos(false);

        processoService.criarProcesso(mock(ProcessoAppCriacaoRequest.class), new Usuario());

        processoService.listarProcessos(pageable, null, null, null, null, null, null);
        clienteService.listarTodos(false);

        verify(readProcesso, times(2)).listarProcessos(pageable, null, null, null, null, null, null);
        verify(readCliente, times(2)).listarTodos(false);
    }

    @Test
    @DisplayName("Solicitações: deve cachear pendentes e filtros sem texto, ignorar pesquisa textual e invalidar no aceite")
    void solicitacoesDeveCachearEInvalidarCorretamente() {
        Pageable pageable = PageRequest.of(0, 20);
        Page<SolicitacaoDuvidaListarResponse> page = new PageImpl<>(List.of(), pageable, 0);
        when(listarSolicitacoesPendentes.listarPendentes(pageable)).thenReturn(page);
        when(filtrarSolicitacoes.filtrar("SP", true, null, null, null, pageable)).thenReturn(page);
        when(filtrarSolicitacoes.filtrar(null, null, "maria", null, null, pageable)).thenReturn(page);
        when(readCliente.listarTodos()).thenReturn(List.of());
        when(readProcesso.listarProcessos(pageable)).thenReturn(new PageImpl<>(List.of(), pageable, 0));

        solicitacaoDuvidaService.listarPendentes(pageable);
        solicitacaoDuvidaService.listarPendentes(pageable);
        verify(listarSolicitacoesPendentes, times(1)).listarPendentes(pageable);

        solicitacaoDuvidaService.filtrar("SP", true, null, null, null, pageable);
        solicitacaoDuvidaService.filtrar("sp", true, "", null, null, pageable);
        verify(filtrarSolicitacoes, times(1)).filtrar("SP", true, null, null, null, pageable);

        solicitacaoDuvidaService.filtrar(null, null, "maria", null, null, pageable);
        solicitacaoDuvidaService.filtrar(null, null, "maria", null, null, pageable);
        verify(filtrarSolicitacoes, times(2)).filtrar(null, null, "maria", null, null, pageable);

        clienteService.listarTodos();
        processoService.listarProcessos(pageable);

        solicitacaoDuvidaService.aceitar(1L, mock(SolicitacaoAceiteRequest.class), new Usuario());

        solicitacaoDuvidaService.listarPendentes(pageable);
        clienteService.listarTodos();
        processoService.listarProcessos(pageable);

        verify(listarSolicitacoesPendentes, times(2)).listarPendentes(pageable);
        verify(readCliente, times(2)).listarTodos();
        verify(readProcesso, times(2)).listarProcessos(pageable);
    }

    @Test
    @DisplayName("Clientes: atualizar cliente deve invalidar clientes, processos e solicitações")
    void atualizarClienteDeveInvalidarTresCaches() {
        Pageable pageable = PageRequest.of(0, 6);
        when(readCliente.listarTodos(true)).thenReturn(List.of());
        when(readProcesso.listarProcessos(pageable)).thenReturn(new PageImpl<>(List.of(), pageable, 0));
        when(listarSolicitacoesPendentes.listarPendentes(pageable)).thenReturn(new PageImpl<>(List.of(), pageable, 0));
        when(updateCliente.atualizarCliente(any(), any())).thenReturn(mock(ClienteDetalhesResponse.class));

        clienteService.listarTodos(true);
        processoService.listarProcessos(pageable);
        solicitacaoDuvidaService.listarPendentes(pageable);

        clienteService.atualizar(5L, mock(ClienteAtualizacaoRequest.class));

        clienteService.listarTodos(true);
        processoService.listarProcessos(pageable);
        solicitacaoDuvidaService.listarPendentes(pageable);

        verify(readCliente, times(2)).listarTodos(true);
        verify(readProcesso, times(2)).listarProcessos(pageable);
        verify(listarSolicitacoesPendentes, times(2)).listarPendentes(pageable);
    }

    @Test
    @DisplayName("Usuários e Cargos: busca textual sem cache e renomeação de cargo invalida usuários")
    void usuariosECargosCacheEInvalidacao() {
        Pageable pageable = PageRequest.of(0, 10);
        when(readUsuario.listarTodos()).thenReturn(List.of(new UsuarioListarResponse(
                1L, "Ana", "ana@sgpj.com", 1L, "ADMIN", LocalDateTime.now(), true)));
        when(readUsuario.listarPorCargo("ADMIN")).thenReturn(List.of());
        when(readUsuario.buscarPorNomeOuEmail("ana")).thenReturn(List.of());
        when(readCargo.listarPaginado(pageable)).thenReturn(new PageImpl<>(List.of(), pageable, 0));
        when(updateCargo.renomearCargo(any(), any())).thenReturn(new CargoResponse(2L, "ADVOGADO", List.of()));

        usuarioService.listarTodos();
        usuarioService.listarTodos();
        verify(readUsuario, times(1)).listarTodos();

        usuarioService.listarPorCargo("ADMIN");
        usuarioService.listarPorCargo(" admin ");
        verify(readUsuario, times(1)).listarPorCargo("ADMIN");

        usuarioService.buscarPorNomeOuEmail("ana");
        usuarioService.buscarPorNomeOuEmail("ana");
        verify(readUsuario, times(2)).buscarPorNomeOuEmail("ana");

        cargoService.listarPaginado(pageable);
        cargoService.listarPaginado(pageable);
        verify(readCargo, times(1)).listarPaginado(pageable);

        cargoService.renomear(2L, new RenomearCargoRequest("ADVOGADO"));

        cargoService.listarPaginado(pageable);
        usuarioService.listarTodos();
        verify(readCargo, times(2)).listarPaginado(pageable);
        verify(readUsuario, times(2)).listarTodos();
    }

    @Test
    @DisplayName("Catálogos auxiliares: fases, tribunais e prioridades devem retornar do cache")
    void catalogosAuxiliaresDevemSerCacheados() {
        when(faseProcessoRepository.findAll()).thenReturn(List.of(new FaseProcesso(1L, "INICIAL")));
        when(siglaTribunalRepository.findAll()).thenReturn(List.of(new SiglaTribunal(1L, "TJSP")));
        when(prioridadeRepository.findAll()).thenReturn(List.of(new Prioridade(1L, "ALTA")));

        List<FaseProcessoResponse> f1 = faseProcessoService.listarFases();
        List<FaseProcessoResponse> f2 = faseProcessoService.listarFases();
        List<SiglaTribunalResponse> t1 = siglaTribunalService.listarTribunais();
        List<SiglaTribunalResponse> t2 = siglaTribunalService.listarTribunais();
        List<PrioridadeResponse> p1 = prioridadeService.listarPrioridades();
        List<PrioridadeResponse> p2 = prioridadeService.listarPrioridades();

        assertEquals(f1, f2);
        assertEquals(t1, t2);
        assertEquals(p1, p2);
        verify(faseProcessoRepository, times(1)).findAll();
        verify(siglaTribunalRepository, times(1)).findAll();
        verify(prioridadeRepository, times(1)).findAll();
    }
}
