package br.com.sgpj.config.cache;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

import java.util.List;

/**
 * Representação serializável de {@link Page} para armazenamento seguro em JSON no Redis,
 * preservando conteúdo, paginação, total de elementos e ordenação.
 */
public record CachedPage<T>(
        List<T> content,
        int pageNumber,
        int pageSize,
        long totalElements,
        boolean unpaged,
        List<CachedSortOrder> sortOrders
) {

    public record CachedSortOrder(String property, String direction, String nullHandling) {
        static CachedSortOrder from(Sort.Order order) {
            return new CachedSortOrder(
                    order.getProperty(),
                    order.getDirection().name(),
                    order.getNullHandling().name()
            );
        }

        Sort.Order toOrder() {
            Sort.Direction dir = Sort.Direction.fromString(direction);
            Sort.NullHandling handling = Sort.NullHandling.valueOf(nullHandling);
            return new Sort.Order(dir, property, handling);
        }
    }

    public static <T> CachedPage<T> from(Page<T> page) {
        Pageable pageable = page.getPageable();
        boolean isUnpaged = pageable.isUnpaged();
        int number = isUnpaged ? 0 : pageable.getPageNumber();
        int size = isUnpaged ? Math.max(page.getContent().size(), 1) : pageable.getPageSize();
        List<CachedSortOrder> orders = page.getSort().stream()
                .map(CachedSortOrder::from)
                .toList();

        return new CachedPage<>(
                List.copyOf(page.getContent()),
                number,
                size,
                page.getTotalElements(),
                isUnpaged,
                orders
        );
    }

    public Page<T> toPage() {
        List<T> safeContent = content == null ? List.of() : content;
        if (unpaged) {
            return new PageImpl<>(safeContent, Pageable.unpaged(), totalElements);
        }
        Sort sort = (sortOrders == null || sortOrders.isEmpty())
                ? Sort.unsorted()
                : Sort.by(sortOrders.stream().map(CachedSortOrder::toOrder).toList());
        Pageable pageable = PageRequest.of(pageNumber, Math.max(pageSize, 1), sort);
        return new PageImpl<>(safeContent, pageable, totalElements);
    }
}
