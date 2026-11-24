package com.lechon.ordering.util;

import java.util.Map;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Component;

/** Builds validated database-level Pageables. Only whitelisted sort fields are accepted. */
@Component
public class PageableFactory {
    private final int defaultSize;
    private final int maxSize;

    public PageableFactory(@Value("${app.pagination.default-size:20}") int defaultSize,
                           @Value("${app.pagination.max-size:100}") int maxSize) {
        this.defaultSize = defaultSize;
        this.maxSize = maxSize;
    }

    /**
     * @param allowed       API sort name to entity property
     * @param defaultSort   API sort name used when {@code sort} is missing
     * @param defaultDesc   direction used when {@code direction} is missing
     */
    public Pageable create(int page, Integer size, String sort, String direction,
                           Map<String, String> allowed, String defaultSort, boolean defaultDesc) {
        if (page < 0) throw Errors.badRequest("page must be 0 or greater");
        int effectiveSize = size == null ? defaultSize : size;
        if (effectiveSize < 1 || effectiveSize > maxSize)
            throw Errors.badRequest("size must be between 1 and " + maxSize);
        String sortName = (sort == null || sort.isBlank()) ? defaultSort : sort;
        String property = allowed.get(sortName);
        if (property == null)
            throw Errors.badRequest("Unsupported sort field. Allowed: " + String.join(", ", allowed.keySet()));
        boolean desc = defaultDesc;
        if (direction != null && !direction.isBlank()) {
            if (direction.equalsIgnoreCase("asc")) desc = false;
            else if (direction.equalsIgnoreCase("desc")) desc = true;
            else throw Errors.badRequest("direction must be asc or desc");
        }
        Sort order = Sort.by(desc ? Sort.Direction.DESC : Sort.Direction.ASC, property);
        // Secondary sort on id keeps paging stable when the primary values tie.
        if (!"id".equals(property)) order = order.and(Sort.by(Sort.Direction.ASC, "id"));
        return PageRequest.of(page, effectiveSize, order);
    }
}
