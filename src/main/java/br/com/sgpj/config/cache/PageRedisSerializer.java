package br.com.sgpj.config.cache;

import com.fasterxml.jackson.databind.JavaType;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.data.domain.Page;
import org.springframework.data.redis.serializer.RedisSerializer;
import org.springframework.data.redis.serializer.SerializationException;

import java.io.IOException;

/**
 * Serializer Redis tipado para {@link Page}, delegando a persistência para {@link CachedPage}.
 */
public class PageRedisSerializer<T> implements RedisSerializer<Page<T>> {

    private final ObjectMapper objectMapper;
    private final JavaType cachedPageType;

    public PageRedisSerializer(ObjectMapper objectMapper, Class<T> itemType) {
        this.objectMapper = objectMapper;
        this.cachedPageType = objectMapper.getTypeFactory()
                .constructParametricType(CachedPage.class, itemType);
    }

    @Override
    public byte[] serialize(Page<T> value) throws SerializationException {
        if (value == null) {
            return new byte[0];
        }
        try {
            return objectMapper.writeValueAsBytes(CachedPage.from(value));
        } catch (IOException ex) {
            throw new SerializationException("Erro ao serializar Page para cache Redis", ex);
        }
    }

    @Override
    public Page<T> deserialize(byte[] bytes) throws SerializationException {
        if (bytes == null || bytes.length == 0) {
            return null;
        }
        try {
            CachedPage<T> cached = objectMapper.readValue(bytes, cachedPageType);
            return cached == null ? null : cached.toPage();
        } catch (IOException ex) {
            throw new SerializationException("Erro ao desserializar Page do cache Redis", ex);
        }
    }
}
