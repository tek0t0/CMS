package io.github.tek0t0.signage.common;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

class PaginationTests {

    @Test
    void appliesDefaultSortWithIdAsTieBreaker() {
        Pageable result = Pagination.withStableSort(PageRequest.of(2, 30), Sort.by("name"));

        assertThat(result.getSort()).isEqualTo(Sort.by("name").and(Sort.by("id")));
    }

    @Test
    void keepsPageNumberAndSize() {
        Pageable result = Pagination.withStableSort(PageRequest.of(2, 30), Sort.by("name"));

        assertThat(result.getPageNumber()).isEqualTo(2);
        assertThat(result.getPageSize()).isEqualTo(30);
    }

    @Test
    void ignoresClientSort() {
        Pageable clientSorted = PageRequest.of(0, 20, Sort.by(Sort.Direction.DESC, "createdBy"));

        Pageable result = Pagination.withStableSort(clientSorted, Sort.by("name"));

        assertThat(result.getSort()).isEqualTo(Sort.by("name").and(Sort.by("id")));
    }
}
