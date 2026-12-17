package io.github.carlosolles.vinylshop.repository;

import io.github.carlosolles.vinylshop.domain.Cart;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Cart persistence (Task 21). Lines are saved, updated and deleted through their
 * {@link Cart} (cascade and orphan removal), so there is no repository for them.
 */
public interface CartRepository extends JpaRepository<Cart, UUID> {}
