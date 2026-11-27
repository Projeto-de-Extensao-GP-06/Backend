package br.com.sgpj.config.cache;

import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.Locale;
import java.util.stream.Collectors;

/**
 * Gerador determinístico e normalizado de chaves para entradas do Spring Cache.
 */
@Component("cacheKey")
public class CacheKeyGenerator {

    public String pageable(Pageable pageable) {
        if (pageable == null || pageable.isUnpaged()) {
            return "unpaged";
        }
        String sort = pageable.getSort().stream()
                .map(order -> order.getProperty() + ":" + order.getDirection().name() + ":" + order.getNullHandling().name())
                .collect(Collectors.joining(","));
        return "p=" + pageable.getPageNumber() + "|s=" + pageable.getPageSize() + "|sort=" + sort;
    }

    public String processos(
            Pageable pageable,
            String status,
            Long faseId,
            Long tribunalId,
            Long prioridadeId,
            String audiencia
    ) {
        return "status=" + normalizarUpper(status)
                + "|fase=" + valorOuVazio(faseId)
                + "|tribunal=" + valorOuVazio(tribunalId)
                + "|prioridade=" + valorOuVazio(prioridadeId)
                + "|audiencia=" + normalizarUpper(audiencia)
                + "|" + pageable(pageable);
    }

    public String solicitacoesFiltrar(
            String estado,
            Boolean isPF,
            LocalDateTime dataInicio,
            LocalDateTime dataFim,
            Pageable pageable
    ) {
        return "estado=" + normalizarUpper(estado)
                + "|pf=" + valorOuVazio(isPF)
                + "|ini=" + valorOuVazio(dataInicio)
                + "|fim=" + valorOuVazio(dataFim)
                + "|" + pageable(pageable);
    }

    public String cargo(String cargo) {
        return "cargo:" + normalizarLower(cargo);
    }

    private String normalizarUpper(String valor) {
        return valor == null || valor.isBlank() ? "" : valor.trim().toUpperCase(Locale.ROOT);
    }

    private String normalizarLower(String valor) {
        return valor == null || valor.isBlank() ? "" : valor.trim().toLowerCase(Locale.ROOT);
    }

    private String valorOuVazio(Object valor) {
        return valor == null ? "" : String.valueOf(valor);
    }
}
