package io.github.carlosolles.vinylshop.repository;

import io.github.carlosolles.vinylshop.domain.DiscountCode;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

/** The discount codes of the shop (Task 85, issue #133). */
public interface DiscountCodeRepository extends JpaRepository<DiscountCode, Long> {

    /** Exact match: codes are stored in capital letters, without spaces around them. */
    Optional<DiscountCode> findByCode(String code);
}
