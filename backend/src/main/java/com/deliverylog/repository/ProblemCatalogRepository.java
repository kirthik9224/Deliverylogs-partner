package com.deliverylog.repository;

import com.deliverylog.entity.ProblemCatalog;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ProblemCatalogRepository extends JpaRepository<ProblemCatalog, Long> {
    List<ProblemCatalog> findByActiveTrueOrderByProblemNumberAsc();
    Optional<ProblemCatalog> findByCode(String code);
}
