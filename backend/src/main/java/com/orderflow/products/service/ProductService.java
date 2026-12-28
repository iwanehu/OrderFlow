package com.orderflow.products.service;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.orderflow.products.dto.ProductRequest;
import com.orderflow.products.dto.ProductResponse;
import com.orderflow.products.entity.Product;
import com.orderflow.products.mapper.ProductMapper;
import com.orderflow.products.repository.ProductRepository;
import com.orderflow.products.dto.ProductUpdateRequest;;

@Service
@Transactional(
    readOnly = true
)
public class ProductService {

    private final ProductRepository repository;
    private final ProductMapper mapper;

    public ProductService(ProductRepository repository, ProductMapper mapper) {
        this.repository = repository;
        this.mapper = mapper;
    }

    public List<ProductResponse> findAll(){
        return repository.findAll()
            .stream()
            .map(mapper::toResponse)
            .toList();
    }

    public ProductResponse findById(Long id){
        Product product = findProduct(id);
        
        return mapper.toResponse(product);
    }

    @Transactional
    public ProductResponse create(ProductRequest request){
        Product product = new Product(
            request.name(),
            request.description(),
            request.price(),
            request.stock()
        );

        return mapper.toResponse(repository.save(product));
        
    }

 
@Transactional
public ProductResponse update(
        Long id,
        ProductUpdateRequest request
) {
    Product product = findProduct(id);

    product.setName(request.name());
    product.setDescription(request.description());
    product.setPrice(request.price());

    return mapper.toResponse(repository.save(product));
}



@Transactional
    public void delete(Long id){
        Product product = findProduct(id);
        repository.delete(product);
    }


private Product findProduct(Long id){

    return repository.findById(id)
        .orElseThrow(()-> new ResponseStatusException(HttpStatus.NOT_FOUND,
            "Product not found: "+ id
        ));
       
    }

  


}
