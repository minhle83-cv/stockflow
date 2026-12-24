package com.example.stockflow.service;

import com.example.stockflow.exception.BadRequestException;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;

import java.util.Set;

final class PageQuery {

    private PageQuery() {
    }

    static PageRequest of(int page, int size, String sortBy, String sortDir, Set<String> allowedFields) {
        if (page < 0 || size < 1 || size > 100 || (long) page * size > Integer.MAX_VALUE) {
            throw new BadRequestException("Use page >= 0, size between 1 and 100, and an offset within the supported range");
        }
        if (!allowedFields.contains(sortBy)) {
            throw new BadRequestException("Unsupported sort field");
        }
        Sort.Direction direction = Sort.Direction.fromOptionalString(sortDir)
                .orElseThrow(() -> new BadRequestException("sortDir must be asc or desc"));
        Sort sort = Sort.by(direction, sortBy);
        return PageRequest.of(page, size, "id".equals(sortBy) ? sort : sort.and(Sort.by("id")));
    }
}
