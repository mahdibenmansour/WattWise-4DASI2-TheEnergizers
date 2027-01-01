package tn.wattwise.ms2.dto;

import org.springframework.data.domain.Page;

import java.util.List;
import java.util.function.Function;

/** Page format shared by all WattWise services. */
public record PageResponse<T>(List<T> content, int page, int size, long totalElements) {

    public static <E, T> PageResponse<T> of(Page<E> page, Function<E, T> mapper) {
        return new PageResponse<>(page.map(mapper).getContent(), page.getNumber(), page.getSize(), page.getTotalElements());
    }
}
