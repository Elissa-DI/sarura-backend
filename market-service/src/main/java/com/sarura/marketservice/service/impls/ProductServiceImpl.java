package com.sarura.marketservice.service.impls;

import com.sarura.marketservice.client.UserClient;
import com.sarura.marketservice.entities.Product;
import com.sarura.marketservice.exceptions.BadRequestException;
import com.sarura.marketservice.repositories.IProductRepository;
import com.sarura.marketservice.requests.CreateProductRequest;
import com.sarura.marketservice.service.IProductService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import java.util.UUID;

@Service
@RequiredArgsConstructor
public class ProductServiceImpl  implements IProductService {
    private final IProductRepository productRepository;
    private final UserClient userClient;


    @Override
    public Product createProduct(CreateProductRequest createProductRequest,String authToken) {
        UUID currentUserId = userClient.getCurrentUserId(authToken);
        Product product = Product
                .builder()
                .name(createProductRequest.getName())
                .unitPrice(createProductRequest.getUnitPrice())
                .quantity(createProductRequest.getQuantity())
                .category(createProductRequest.getCategory())
                .ownerId(currentUserId)
                .build();
        if (createProductRequest.getImage() != null && !createProductRequest.getImage().isEmpty()) {
            try {
                product.setImage(createProductRequest.getImage().getBytes());
            }
            catch (Exception e) {
                e.printStackTrace();
            }
        }
        return  this.productRepository.save(product);

    }


    @Override
    public Page<Product> getProducts(Pageable pageable) {
        return this.productRepository.findAll(pageable);
    }

    @Override
    public Product getProductById(UUID id) {
        return this.productRepository.findById(id).orElseThrow(
                ()-> new BadRequestException("Product not found")
        );
    }

    @Override
    public Page<Product> getProductsByOwnerId(Pageable pageable, String authToken) {
        UUID currentUserId = userClient.getCurrentUserId(authToken);
        return  this.productRepository.findByOwnerId(currentUserId, pageable);


    }
}
