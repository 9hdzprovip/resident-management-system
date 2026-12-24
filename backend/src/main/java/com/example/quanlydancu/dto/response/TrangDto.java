package com.example.quanlydancu.dto.response;

import org.springframework.data.domain.Page;

import java.util.List;
import java.util.function.Function;

/** Một trang của danh sách dài. {@code trang} đếm từ 1. */
public record TrangDto<T>(List<T> duLieu, int trang, int kichThuoc, long tongSo) {

    public static <E, T> TrangDto<T> tu(Page<E> page, Function<E, T> doi) {
        return new TrangDto<>(page.getContent().stream().map(doi).toList(),
                page.getNumber() + 1, page.getSize(), page.getTotalElements());
    }
}
