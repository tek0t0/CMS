package io.github.tek0t0.signage.common;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Test-only endpoints that trigger each kind of error handled by {@link ApiExceptionHandler}. */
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
}
