package com.example.order.mapper;

import com.example.order.dto.response.PageResponse;
import org.mapstruct.Mapper;
import org.springframework.data.domain.Page;

import java.util.List;
import java.util.function.Function;

/**
 * Utility mapper for converting Spring Data Page objects to custom PageResponse DTOs.
 */
@Mapper(componentModel = "spring")
public interface PageMapper {

    /**
     * Convert Spring Data Page to PageResponse with content transformation
     */
    default <T, R> PageResponse<R> toPageResponse(Page<T> page, Function<List<T>, List<R>> contentMapper) {
        return new PageResponse<>(
            contentMapper.apply(page.getContent()),
            page.getNumber(),
            page.getSize(),
            page.getTotalElements(),
            page.getTotalPages(),
            page.isFirst(),
            page.isLast()
        );
    }

    /**
     * Convert Spring Data Page to PageResponse without transformation
     */
    default <T> PageResponse<T> toPageResponse(Page<T> page) {
        return new PageResponse<>(
            page.getContent(),
            page.getNumber(),
            page.getSize(),
            page.getTotalElements(),
            page.getTotalPages(),
            page.isFirst(),
            page.isLast()
        );
    }
}
