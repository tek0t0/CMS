package io.github.tek0t0.signage.security;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/**
 * Test-only admin endpoints, one per row of the role matrix. Real endpoints use the same annotations, so
 * this proves the URL rules, the annotations and the role hierarchy together.
 */
@RestController
@RequestMapping("/v1/admin/role-probe")
class RoleProbeController {

    /** No annotation: the URL rule for {@code /v1/admin/**} alone requires {@code VIEWER}. */
    @GetMapping("/read")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void read() {}

    @PostMapping("/operate")
    @RequireOperator
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void operate() {}

    @PostMapping("/administer")
    @RequireOrgAdmin
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void administer() {}
}
