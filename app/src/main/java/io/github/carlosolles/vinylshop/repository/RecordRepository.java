package io.github.carlosolles.vinylshop.repository;

import io.github.carlosolles.vinylshop.domain.Record;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Catalogue persistence. Paging comes from {@link JpaRepository}; the filter and
 * search queries are added by Tasks 19 and 20.
 */
public interface RecordRepository extends JpaRepository<Record, Long> {}
