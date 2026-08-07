package com.sarura.marketservice.service;

import com.sarura.marketservice.entities.Product;
import com.sarura.marketservice.requests.CreateProductRequest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.UUID;

public interface IProductService {

    Product createProduct(CreateProductRequest createProductRequest,String authToken);
    Page<Product> getProducts(Pageable pageable);
    Product getProductById(UUID id);
    Page<Product> getProductsByOwnerId(Pageable pageable,String authToken);
}
