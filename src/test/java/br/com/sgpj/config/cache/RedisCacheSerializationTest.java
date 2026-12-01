package br.com.sgpj.config.cache;

import br.com.sgpj.dto.response.CargoResponse;
import br.com.sgpj.dto.response.Cliente.ClienteListarResponse;
import br.com.sgpj.dto.response.FaseProcessoResponse;
import br.com.sgpj.dto.response.PermissaoResponse;
import br.com.sgpj.dto.response.PrioridadeResponse;
import br.com.sgpj.dto.response.Processos.ProcessoAppMiniResponse;
import br.com.sgpj.dto.response.SiglaTribunalResponse;
import br.com.sgpj.dto.response.Solicitacao.SolicitacaoDuvidaListarResponse;
import br.com.sgpj.dto.response.Usuario.UsuarioListarResponse;
import br.com.sgpj.entity.ComoConheceuEnum;
import br.com.sgpj.entity.Processo.FaseProcesso;
import br.com.sgpj.entity.Processo.Prioridade;
import br.com.sgpj.entity.Processo.SiglaTribunal;
import br.com.sgpj.entity.Processo.StatusProcesso;
import br.com.sgpj.entity.SolicitacaoStatus;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.cache.support.NoOpCache;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

@DisplayName("Serialização Redis, Geração de Chaves e ErrorHandler")
class RedisCacheSerializationTest {

    private final ObjectMapper cacheMapper = RedisCacheConfig.createCacheObjectMapper();

    @Test
    @DisplayName("Deve serializar e desserializar Page<ProcessoAppMiniResponse> preservando entidades sem setters e Sort")
    void deveSerializarEDesserializarPaginaProcessos() {
        PageRedisSerializer<ProcessoAppMiniResponse> serializer =
                new PageRedisSerializer<>(cacheMapper, ProcessoAppMiniResponse.class);

        ProcessoAppMiniResponse item = new ProcessoAppMiniResponse(
                10L,
                20L,
                "Empresa Exemplo Ltda",
                new Prioridade(1L, "ALTA"),
                new FaseProcesso(2L, "INICIAL"),
                StatusProcesso.ATIVO,
                LocalDateTime.of(2026, 6, 15, 14, 30),
                new SiglaTribunal(3L, "TJSP"),
                "00012345620268260100"
        );
        Pageable pageable = PageRequest.of(
                1,
                6,
                Sort.by(new Sort.Order(Sort.Direction.ASC, "dataAudiencia", Sort.NullHandling.NULLS_LAST))
        );
        Page<ProcessoAppMiniResponse> original = new PageImpl<>(List.of(item), pageable, 15L);

        byte[] bytes = serializer.serialize(original);
        Page<ProcessoAppMiniResponse> restaurada = serializer.deserialize(bytes);

        assertNotNull(restaurada);
        assertEquals(15L, restaurada.getTotalElements());
        assertEquals(1, restaurada.getNumber());
        assertEquals(6, restaurada.getSize());
        Sort.Order order = restaurada.getSort().getOrderFor("dataAudiencia");
        assertNotNull(order);
        assertEquals(Sort.Direction.ASC, order.getDirection());
        assertEquals(Sort.NullHandling.NULLS_LAST, order.getNullHandling());

        ProcessoAppMiniResponse itemRestaurado = restaurada.getContent().getFirst();
        assertEquals(10L, itemRestaurado.id());
        assertEquals("Empresa Exemplo Ltda", itemRestaurado.clientNomeRazaoSocial());
        assertEquals(1L, itemRestaurado.prioridade().getId());
        assertEquals("ALTA", itemRestaurado.prioridade().getNome());
        assertEquals(2L, itemRestaurado.faseProcesso().getId());
        assertEquals("INICIAL", itemRestaurado.faseProcesso().getNome());
        assertEquals(3L, itemRestaurado.siglaTribunal().getId());
        assertEquals("TJSP", itemRestaurado.siglaTribunal().getNome());
        assertEquals(LocalDateTime.of(2026, 6, 15, 14, 30), itemRestaurado.dataAudiencia());
    }

    @Test
    @DisplayName("Deve serializar e desserializar Page<SolicitacaoDuvidaListarResponse> e Page<CargoResponse>")
    void deveSerializarPaginasDeSolicitacoesECargos() {
        PageRedisSerializer<SolicitacaoDuvidaListarResponse> solSerializer =
                new PageRedisSerializer<>(cacheMapper, SolicitacaoDuvidaListarResponse.class);
        SolicitacaoDuvidaListarResponse sol = new SolicitacaoDuvidaListarResponse(
                30L, 10L, "Maria Silva", "maria@email.com", "11999999999", "SP",
                "10108901220228260292", "Dúvida", ComoConheceuEnum.INSTAGRAM,
                LocalDateTime.of(2026, 5, 30, 10, 0), SolicitacaoStatus.PENDENTE,
                true, null, null, null, LocalDateTime.of(2026, 5, 30, 10, 5), "Advogada"
        );
        Page<SolicitacaoDuvidaListarResponse> solPage = solSerializer.deserialize(
                solSerializer.serialize(new PageImpl<>(List.of(sol), Pageable.unpaged(), 1))
        );
        assertNotNull(solPage);
        assertTrue(solPage.getPageable().isUnpaged());
        assertEquals("Maria Silva", solPage.getContent().getFirst().nomeCompleto());

        PageRedisSerializer<CargoResponse> cargoSerializer =
                new PageRedisSerializer<>(cacheMapper, CargoResponse.class);
        CargoResponse cargo = new CargoResponse(
                1L, "ADMIN", List.of(new PermissaoResponse(99L, "TODAS AS PERMISSÕES"))
        );
        Page<CargoResponse> cargoPage = cargoSerializer.deserialize(
                cargoSerializer.serialize(new PageImpl<>(List.of(cargo), PageRequest.of(0, 10), 1))
        );
        assertNotNull(cargoPage);
        assertEquals("ADMIN", cargoPage.getContent().getFirst().nome());
        assertEquals("TODAS AS PERMISSÕES", cargoPage.getContent().getFirst().permissoes().getFirst().nome());
    }

    @Test
    @DisplayName("Deve serializar e desserializar listas imutáveis de clientes, usuários e catálogos")
    void deveSerializarEDesserializarListasImutaveis() {
        ListRedisSerializer<ClienteListarResponse> clienteSerializer =
                new ListRedisSerializer<>(cacheMapper, ClienteListarResponse.class);
        List<ClienteListarResponse> clientes = List.of(new ClienteListarResponse(
                1L, "João da Silva", "12345678901", true, "joao@email.com",
                "Ativo", ComoConheceuEnum.INDICACAO,
                LocalDateTime.of(2026, 5, 16, 10, 30), LocalDateTime.of(2026, 5, 16, 14, 0)
        ));
        List<ClienteListarResponse> clientesOut = clienteSerializer.deserialize(clienteSerializer.serialize(clientes));
        assertNotNull(clientesOut);
        assertEquals("João da Silva", clientesOut.getFirst().nomeRazaoSocial());

        ListRedisSerializer<UsuarioListarResponse> usuarioSerializer =
                new ListRedisSerializer<>(cacheMapper, UsuarioListarResponse.class);
        List<UsuarioListarResponse> usuarios = List.of(new UsuarioListarResponse(
                1L, "Thauany Bezerra", "thauany@gmail.com", 1L, "ADMIN",
                LocalDateTime.of(2026, 4, 18, 9, 0), true
        ));
        List<UsuarioListarResponse> usuariosOut = usuarioSerializer.deserialize(usuarioSerializer.serialize(usuarios));
        assertNotNull(usuariosOut);
        assertEquals("Thauany Bezerra", usuariosOut.getFirst().nome());

        ListRedisSerializer<FaseProcessoResponse> faseSerializer =
                new ListRedisSerializer<>(cacheMapper, FaseProcessoResponse.class);
        assertEquals("INICIAL", faseSerializer.deserialize(
                faseSerializer.serialize(List.of(new FaseProcessoResponse(1L, "INICIAL")))
        ).getFirst().nome());

        ListRedisSerializer<SiglaTribunalResponse> tribunalSerializer =
                new ListRedisSerializer<>(cacheMapper, SiglaTribunalResponse.class);
        assertEquals("TJSP", tribunalSerializer.deserialize(
                tribunalSerializer.serialize(List.of(new SiglaTribunalResponse(1L, "TJSP")))
        ).getFirst().siglaTribunal());

        ListRedisSerializer<PrioridadeResponse> prioridadeSerializer =
                new ListRedisSerializer<>(cacheMapper, PrioridadeResponse.class);
        assertEquals("ALTA", prioridadeSerializer.deserialize(
                prioridadeSerializer.serialize(List.of(new PrioridadeResponse(1L, "ALTA")))
        ).getFirst().nome());
    }

    @Test
    @DisplayName("Deve tratar valores nulos ou vazios nos serializers sem falhar")
    void deveTratarNulosEVaziosNosSerializers() {
        PageRedisSerializer<CargoResponse> pageSerializer = new PageRedisSerializer<>(cacheMapper, CargoResponse.class);
        ListRedisSerializer<PrioridadeResponse> listSerializer = new ListRedisSerializer<>(cacheMapper, PrioridadeResponse.class);

        assertEquals(0, pageSerializer.serialize(null).length);
        assertNull(pageSerializer.deserialize(null));
        assertNull(pageSerializer.deserialize(new byte[0]));

        assertEquals(0, listSerializer.serialize(null).length);
        assertNull(listSerializer.deserialize(null));
        assertNull(listSerializer.deserialize(new byte[0]));
    }

    @Test
    @DisplayName("Deve gerar chaves determinísticas e normalizadas no CacheKeyGenerator")
    void deveGerarChavesNormalizadas() {
        CacheKeyGenerator generator = new CacheKeyGenerator();
        Pageable pageable = PageRequest.of(0, 6, Sort.by(
                Sort.Order.asc("cliente.nomeRazaoSocial"),
                new Sort.Order(Sort.Direction.ASC, "dataAudiencia", Sort.NullHandling.NULLS_LAST)
        ));

        String k1 = generator.processos(pageable, " ativo ", 1L, null, 2L, " com ");
        String k2 = generator.processos(pageable, "ATIVO", 1L, null, 2L, "COM");
        assertEquals(k1, k2);
        assertTrue(k1.contains("p=0|s=6|sort=cliente.nomeRazaoSocial:ASC:NATIVE,dataAudiencia:ASC:NULLS_LAST"));

        assertEquals("unpaged", generator.pageable(Pageable.unpaged()));
        assertEquals("unpaged", generator.pageable(null));
        assertEquals("cargo:advogado", generator.cargo("  Advogado "));
        assertEquals(
                generator.solicitacoesFiltrar(" sp ", true, null, null, PageRequest.of(0, 20)),
                generator.solicitacoesFiltrar("SP", true, null, null, PageRequest.of(0, 20))
        );
    }

    @Test
    @DisplayName("ResilientCacheErrorHandler não deve propagar exceções em falhas do Redis")
    void resilientErrorHandlerNaoDevePropagarExcecoes() {
        RedisCacheConfig.ResilientCacheErrorHandler handler = new RedisCacheConfig.ResilientCacheErrorHandler();
        NoOpCache cache = new NoOpCache("processos:listagem");
        RuntimeException erro = new RuntimeException("Connection refused");

        assertDoesNotThrow(() -> handler.handleCacheGetError(erro, cache, "k1"));
        assertDoesNotThrow(() -> handler.handleCachePutError(erro, cache, "k1", "v1"));
        assertDoesNotThrow(() -> handler.handleCacheEvictError(erro, cache, "k1"));
        assertDoesNotThrow(() -> handler.handleCacheClearError(erro, null));
    }
}
