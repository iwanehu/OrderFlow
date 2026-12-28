package com.orderflow.products.controller;

import java.net.URI;
import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.orderflow.products.dto.ProductRequest;
import com.orderflow.products.dto.ProductResponse;
import com.orderflow.products.service.ProductService;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;
import com.orderflow.products.dto.ProductUpdateRequest;
import jakarta.validation.Valid;



@RestController
@RequestMapping("/api/products")
public class ProductController {

    private final ProductService service;

    public ProductController(ProductService service) {
        this.service = service;
    }


    @GetMapping
    public List<ProductResponse> findAll(){
        return service.findAll();
    }
    

    @GetMapping("/{id}")
    public ProductResponse findById(@PathVariable Long id){
        return service.findById(id);
    }

    @PostMapping
    public ResponseEntity<ProductResponse> create(
        @Valid @RequestBody ProductRequest request
    ){
        ProductResponse product = service.create(request);
        return  ResponseEntity.
        created(URI.create("/api/products/" + product.id()))
        .body(product);
       
        
    }


  
@PutMapping("/{id}")
public ProductResponse update(
        @PathVariable Long id,
        @Valid @RequestBody ProductUpdateRequest request
) {
    return service.update(id, request);
}


@DeleteMapping("/{id}")
@ResponseStatus(HttpStatus.NO_CONTENT)
public void delete(@PathVariable Long id) {
    service.delete(id);
}

}