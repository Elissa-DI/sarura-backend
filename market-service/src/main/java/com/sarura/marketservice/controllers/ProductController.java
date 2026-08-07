package com.sarura.marketservice.controllers;

import com.sarura.marketservice.domains.ApiResponse;
import com.sarura.marketservice.entities.Product;
import com.sarura.marketservice.requests.CreateProductRequest;
import com.sarura.marketservice.service.impls.ProductServiceImpl;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/product")
@RequiredArgsConstructor
public class ProductController {

    private final ProductServiceImpl productService;

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE, produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<ApiResponse<Product>> createProduct(
            @ModelAttribute CreateProductRequest createProductRequest,
            @RequestHeader("Authorization") String authHeader
            ) {
//        String token = authHeader.substring(7);
        Product response= this.productService.createProduct(createProductRequest,authHeader);
        return new ApiResponse<>(HttpStatus.CREATED,"Product added successfully",response).toResponseEntity();

    }


    @GetMapping(produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<ApiResponse<Page<Product>>> getProducts(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size){

        Pageable pageable = PageRequest.of(page, size);
        Page<Product> response = this.productService.getProducts(pageable);
        return new ApiResponse<>(HttpStatus.OK,"Product list successfully retrieved",response).toResponseEntity();

    }

    @GetMapping(path = "/my-products", produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<ApiResponse<Page<Product>>> getMyProducts(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestHeader("Authorization") String authHeader
            ){

        Pageable pageable = PageRequest.of(page, size);
//        String token = authHeader.substring(7);

        Page<Product> response = this.productService.getProductsByOwnerId(pageable,authHeader);
        return new ApiResponse<>(HttpStatus.OK,"Product list successfully retrieved",response).toResponseEntity();

    }

    @GetMapping(value = "/{id}", produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<ApiResponse<Product>> getProductById(
            @PathVariable UUID  id
            ){



        Product response = this.productService.getProductById(id);
        return new ApiResponse<>(HttpStatus.OK,"Product  successfully retrieved",response).toResponseEntity();

    }

}
