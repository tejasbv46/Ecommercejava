package com.ecommerce.shop.controller;
import com.ecommerce.shop.api.Api;
import com.ecommerce.shop.domain.ProductStatus;
import com.ecommerce.shop.service.CatalogService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import java.math.BigDecimal;
import java.util.*;
@RestController
public class CatalogController {
    private final CatalogService catalog; public CatalogController(CatalogService catalog){this.catalog=catalog;}
    @GetMapping("/api/products") public Api.ProductPage products(@RequestParam(required=false) String q,@RequestParam(required=false) UUID categoryId,@RequestParam(required=false) BigDecimal minPrice,@RequestParam(required=false) BigDecimal maxPrice,@RequestParam(defaultValue="0") int page,@RequestParam(defaultValue="12") int size,@RequestParam(defaultValue="createdAt") String sort,@RequestParam(defaultValue="desc") String direction){return catalog.search(q,categoryId,minPrice,maxPrice,page,size,sort,direction);}
    @GetMapping("/api/products/{id}") public Api.ProductView product(@PathVariable UUID id){return catalog.product(id);}
    @GetMapping("/api/admin/products") public List<Api.ProductView> allProducts(){return catalog.allProducts();}
    @PostMapping("/api/products") @ResponseStatus(HttpStatus.CREATED) public Api.ProductView createProduct(@Valid @RequestBody Api.ProductRequest req){return catalog.createProduct(req);}
    @PutMapping("/api/products/{id}") public Api.ProductView updateProduct(@PathVariable UUID id,@Valid @RequestBody Api.ProductRequest req){return catalog.updateProduct(id,req);}
    @DeleteMapping("/api/products/{id}") @ResponseStatus(HttpStatus.NO_CONTENT) public void deleteProduct(@PathVariable UUID id){catalog.changeStatus(id,ProductStatus.INACTIVE);}
    @PostMapping(value="/api/admin/products/{id}/image",consumes="multipart/form-data") public Api.ProductView upload(@PathVariable UUID id,@RequestPart("image") MultipartFile image){return catalog.uploadImage(id,image);}
    @GetMapping("/api/categories") public List<Api.CategoryView> categories(){return catalog.categories();}
    @PostMapping("/api/categories") @ResponseStatus(HttpStatus.CREATED) public Api.CategoryView createCategory(@Valid @RequestBody Api.CategoryRequest req){return catalog.createCategory(req);}
    @PutMapping("/api/categories/{id}") public Api.CategoryView updateCategory(@PathVariable UUID id,@Valid @RequestBody Api.CategoryRequest req){return catalog.updateCategory(id,req);}
    @DeleteMapping("/api/categories/{id}") @ResponseStatus(HttpStatus.NO_CONTENT) public void deleteCategory(@PathVariable UUID id){catalog.deleteCategory(id);}
}
