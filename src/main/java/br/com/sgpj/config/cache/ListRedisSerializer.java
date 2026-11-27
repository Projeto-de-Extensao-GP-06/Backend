package br.com.sgpj.config.cache;

import com.fasterxml.jackson.databind.JavaType;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.data.redis.serializer.RedisSerializer;
import org.springframework.data.redis.serializer.SerializationException;

import java.io.IOException;
import java.util.List;

/**
 * Serializer Redis tipado para {@link List}, preservando o tipo concreto dos elementos sem polymorphic typing.
 */
public class ListRedisSerializer<T> implements RedisSerializer<List<T>> {

    private final ObjectMapper objectMapper;
    private final JavaType listType;

    public ListRedisSerializer(ObjectMapper objectMapper, Class<T> itemType) {
        this.objectMapper = objectMapper;
        this.listType = objectMapper.getTypeFactory()
                .constructCollectionType(List.class, itemType);
    }

    @Override
    public byte[] serialize(List<T> value) throws SerializationException {
        if (value == null) {
            return new byte[0];
        }
        try {
            return objectMapper.writeValueAsBytes(value);
        } catch (IOException ex) {
            throw new SerializationException("Erro ao serializar List para cache Redis", ex);
        }
    }

    @Override
    public List<T> deserialize(byte[] bytes) throws SerializationException {
        if (bytes == null || bytes.length == 0) {
            return null;
        }
        try {
            return objectMapper.readValue(bytes, listType);
        } catch (IOException ex) {
            throw new SerializationException("Erro ao desserializar List do cache Redis", ex);
        }
    }
}
