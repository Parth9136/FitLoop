package com.fitloop.catalogue.repository;

import com.fitloop.catalogue.model.Product;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;

public interface ProductRepository extends JpaRepository<Product, Long> {
    @Query("select distinct p from com.fitloop.catalogue.model.Product p left join fetch p.variants v left join fetch v.sizeChart where p.active = true")
    List<Product> findByActiveTrue();

    @Query("select distinct p from com.fitloop.catalogue.model.Product p left join fetch p.variants v left join fetch v.sizeChart where p.id = :id")
    Optional<Product> findDetailById(Long id);
}
