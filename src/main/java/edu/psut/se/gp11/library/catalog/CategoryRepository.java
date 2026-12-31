package edu.psut.se.gp11.library.catalog;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

public interface CategoryRepository extends JpaRepository<Category, Long> {

    Optional<Category> findFirstByNameIgnoreCaseOrderById(String name);

    List<Category> findAllByOrderByName();
}
