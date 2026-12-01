package br.com.sgpj.config.cache;

import br.com.sgpj.dto.response.CargoResponse;
import br.com.sgpj.dto.response.Cliente.ClienteListarResponse;
import br.com.sgpj.dto.response.FaseProcessoResponse;
import br.com.sgpj.dto.response.PrioridadeResponse;
import br.com.sgpj.dto.response.Processos.ProcessoAppMiniResponse;
import br.com.sgpj.dto.response.SiglaTribunalResponse;
import br.com.sgpj.dto.response.Solicitacao.SolicitacaoDuvidaListarResponse;
import br.com.sgpj.dto.response.Usuario.UsuarioListarResponse;
import com.fasterxml.jackson.annotation.JsonAutoDetect;
import com.fasterxml.jackson.annotation.PropertyAccessor;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.cache.Cache;
import org.springframework.cache.annotation.CachingConfigurer;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.cache.interceptor.CacheErrorHandler;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.cache.RedisCacheConfiguration;
import org.springframework.data.redis.cache.RedisCacheManager;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.serializer.RedisSerializationContext.SerializationPair;
import org.springframework.data.redis.serializer.RedisSerializer;

import java.time.Duration;
import java.util.Map;

/**
 * Configuração do Spring Cache integrado ao Redis, com serialização JSON tipada,
 * respeito a transações JPA ({@code transactionAware}) e fallback resiliente em falhas de cache.
 */
@Configuration
@EnableCaching
public class RedisCacheConfig implements CachingConfigurer {

    private static final String KEY_PREFIX = "sgpj::";

    public static ObjectMapper createCacheObjectMapper() {
        ObjectMapper mapper = new ObjectMapper();
        mapper.registerModule(new JavaTimeModule());
        mapper.disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);
        mapper.disable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES);
        // Necessário para desserializar entidades sem setters (ex.: Prioridade e FaseProcesso)
        mapper.setVisibility(PropertyAccessor.FIELD, JsonAutoDetect.Visibility.ANY);
        return mapper;
    }

    @Bean
    @ConditionalOnProperty(name = "spring.cache.type", havingValue = "redis", matchIfMissing = true)
    public RedisCacheManager cacheManager(
            RedisConnectionFactory connectionFactory,
            @Value("${sgpj.cache.ttl-minutes:30}") long ttlMinutes
    ) {
        Duration ttl = Duration.ofMinutes(Math.max(ttlMinutes, 1));
        ObjectMapper cacheMapper = createCacheObjectMapper();

        RedisCacheConfiguration baseConfig = RedisCacheConfiguration.defaultCacheConfig()
                .prefixCacheNameWith(KEY_PREFIX)
                .entryTtl(ttl)
                .disableCachingNullValues()
                .serializeKeysWith(SerializationPair.fromSerializer(RedisSerializer.string()));

        Map<String, RedisCacheConfiguration> cacheConfigs = Map.of(
                CacheNames.PROCESSOS_LISTAGEM, pageCacheConfig(baseConfig, cacheMapper, ProcessoAppMiniResponse.class),
                CacheNames.CLIENTES_LISTAGEM, listCacheConfig(baseConfig, cacheMapper, ClienteListarResponse.class),
                CacheNames.SOLICITACOES_LISTAGEM, pageCacheConfig(baseConfig, cacheMapper, SolicitacaoDuvidaListarResponse.class),
                CacheNames.USUARIOS_LISTAGEM, listCacheConfig(baseConfig, cacheMapper, UsuarioListarResponse.class),
                CacheNames.FASES_PROCESSO, listCacheConfig(baseConfig, cacheMapper, FaseProcessoResponse.class),
                CacheNames.SIGLAS_TRIBUNAIS, listCacheConfig(baseConfig, cacheMapper, SiglaTribunalResponse.class),
                CacheNames.PRIORIDADES, listCacheConfig(baseConfig, cacheMapper, PrioridadeResponse.class),
                CacheNames.CARGOS_LISTAGEM, pageCacheConfig(baseConfig, cacheMapper, CargoResponse.class)
        );

        return RedisCacheManager.builder(connectionFactory)
                .cacheDefaults(baseConfig)
                .withInitialCacheConfigurations(cacheConfigs)
                .transactionAware()
                .build();
    }

    @Override
    public CacheErrorHandler errorHandler() {
        return new ResilientCacheErrorHandler();
    }

    private <T> RedisCacheConfiguration pageCacheConfig(
            RedisCacheConfiguration base,
            ObjectMapper mapper,
            Class<T> itemType
    ) {
        return base.serializeValuesWith(
                SerializationPair.fromSerializer(new PageRedisSerializer<>(mapper, itemType))
        );
    }

    private <T> RedisCacheConfiguration listCacheConfig(
            RedisCacheConfiguration base,
            ObjectMapper mapper,
            Class<T> itemType
    ) {
        return base.serializeValuesWith(
                SerializationPair.fromSerializer(new ListRedisSerializer<>(mapper, itemType))
        );
    }

    /**
     * Garante degradação graciosa: se o Redis estiver indisponível ou falhar na serialização,
     * registra o erro e delega a execução normalmente ao banco de dados.
     */
    static final class ResilientCacheErrorHandler implements CacheErrorHandler {

        private static final Logger log = LoggerFactory.getLogger(ResilientCacheErrorHandler.class);

        @Override
        public void handleCacheGetError(RuntimeException exception, Cache cache, Object key) {
            log.warn("[CACHE] Falha ao ler chave '{}' do cache '{}'. Fallback para banco de dados. Causa: {}",
                    key, nomeCache(cache), exception.getMessage());
        }

        @Override
        public void handleCachePutError(RuntimeException exception, Cache cache, Object key, Object value) {
            log.warn("[CACHE] Falha ao gravar chave '{}' no cache '{}'. Causa: {}",
                    key, nomeCache(cache), exception.getMessage());
        }

        @Override
        public void handleCacheEvictError(RuntimeException exception, Cache cache, Object key) {
            log.warn("[CACHE] Falha ao invalidar chave '{}' do cache '{}'. Causa: {}",
                    key, nomeCache(cache), exception.getMessage());
        }

        @Override
        public void handleCacheClearError(RuntimeException exception, Cache cache) {
            log.warn("[CACHE] Falha ao limpar o cache '{}'. Causa: {}",
                    nomeCache(cache), exception.getMessage());
        }

        private String nomeCache(Cache cache) {
            return cache == null ? "desconhecido" : cache.getName();
        }
    }
}
