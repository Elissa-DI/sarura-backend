package com.sarura.marketservice.repositories;

import com.sarura.marketservice.entities.Product;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.UUID;

@Repository
public interface IProductRepository extends JpaRepository<Product, UUID> {
   Page<Product> findByOwnerId(UUID id, Pageable pageable);

}
