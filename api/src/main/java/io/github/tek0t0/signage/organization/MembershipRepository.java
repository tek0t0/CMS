package io.github.tek0t0.signage.organization;

import java.util.Optional;
import java.util.UUID;
import org.springframework.data.repository.Repository;

interface MembershipRepository extends Repository<Membership, UUID> {

    Optional<Membership> findByExternalUserId(String externalUserId);
}
