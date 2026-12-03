package io.github.tek0t0.signage.common;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/**
 * Test-only endpoints: each kind of error handled by {@link ApiExceptionHandler}, and one paginated list
 * that shows how Spring resolves and serializes {@link Pageable} with the application's settings.
 */
@RestController
@RequestMapping("/probe")
class ProbeController {
    record ProbeRequest(@NotBlank String name, @Min(1) int count) {}

    @PostMapping("/validated")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void validated(@Valid @RequestBody ProbeRequest request) {}

    @GetMapping("/items/{id}")
    void item(@PathVariable String id) {
        throw new NotFoundException();
    }

    @GetMapping("/failure")
    void failure() {
        throw new IllegalStateException("internal detail that must not leak");
    }

    @GetMapping("/page")
    Page<String> page(Pageable pageable) {
        Pageable stable = Pagination.withStableSort(pageable, Sort.by("name"));
        return new PageImpl<>(List.of("first", "second"), stable, 2);
    }
}
