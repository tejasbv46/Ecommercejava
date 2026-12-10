package com.ecommerce.shop.service;

import com.ecommerce.shop.api.*;
import com.ecommerce.shop.domain.*;
import com.ecommerce.shop.repository.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.*;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;
import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.*;
import java.util.*;

@Service
public class CatalogService {
    private final ProductRepository products; private final CategoryRepository categories; private final Path uploadPath;
    public CatalogService(ProductRepository products,CategoryRepository categories,@Value("${app.upload-dir:uploads}") String uploadDir){this.products=products;this.categories=categories;this.uploadPath=Path.of(uploadDir).toAbsolutePath().normalize();}
    @Transactional(readOnly=true) public Api.ProductPage search(String q,UUID category,BigDecimal min,BigDecimal max,int page,int size,String sort,String direction){
        if(page<0||size<1||size>100)throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Page must be non-negative and size must be 1–100");
        if(min!=null&&min.signum()<0||max!=null&&max.signum()<0||min!=null&&max!=null&&min.compareTo(max)>0)throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Invalid price range");
        String property=switch(sort==null?"createdAt":sort){case "name"->"name";case "price"->"price";case "createdAt"->"createdAt";default->throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Sort by name, price, or createdAt");};
        Sort.Direction order;try{order=Sort.Direction.fromString(direction==null?"desc":direction);}catch(IllegalArgumentException ex){throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Sort direction must be asc or desc");}
        Page<Product> result=products.search(q==null||q.isBlank()?null:q.trim(),category,min,max,ProductStatus.ACTIVE,PageRequest.of(page,size,Sort.by(order,property)));
        return new Api.ProductPage(result.getContent().stream().map(Views::product).toList(),result.getNumber(),result.getSize(),result.getTotalElements(),result.getTotalPages());
    }
    @Transactional(readOnly=true) public Api.ProductView product(UUID id){Product p=products.findById(id).filter(x->x.getStatus()==ProductStatus.ACTIVE).orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND,"Product not found"));return Views.product(p);}
    @Transactional(readOnly=true) public List<Api.ProductView> allProducts(){return products.findAll(Sort.by("name")).stream().map(Views::product).toList();}
    @Transactional(readOnly=true) public List<Api.CategoryView> categories(){return categories.findAll(Sort.by("name")).stream().map(Views::category).toList();}
    @Transactional public Api.CategoryView createCategory(Api.CategoryRequest req){String name=req.name().trim();if(categories.findByNameIgnoreCase(name).isPresent())throw new ResponseStatusException(HttpStatus.CONFLICT,"Category already exists");return Views.category(categories.save(new Category(name,req.description())));}
    @Transactional public Api.CategoryView updateCategory(UUID id,Api.CategoryRequest req){Category c=categories.findById(id).orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND,"Category not found"));categories.findByNameIgnoreCase(req.name().trim()).filter(other->!other.getId().equals(id)).ifPresent(x->{throw new ResponseStatusException(HttpStatus.CONFLICT,"Category already exists");});c.update(req.name().trim(),req.description());return Views.category(c);}
    @Transactional public void deleteCategory(UUID id){if(!categories.existsById(id))throw new ResponseStatusException(HttpStatus.NOT_FOUND,"Category not found");if(products.findAll().stream().anyMatch(p->p.getCategory().getId().equals(id)))throw new ResponseStatusException(HttpStatus.CONFLICT,"Move or remove products from this category first");categories.deleteById(id);}
    @Transactional public Api.ProductView createProduct(Api.ProductRequest req){return Views.product(products.save(toProduct(req,null)));}
    @Transactional public Api.ProductView updateProduct(UUID id,Api.ProductRequest req){Product p=products.findById(id).orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND,"Product not found"));Product values=toProduct(req,p.getImageUrl());p.update(values.getName(),values.getDescription(),values.getPrice(),values.getDiscountPrice(),values.getBrand(),values.getImageUrl(),values.getStock(),values.getCategory(),req.status()==null?ProductStatus.ACTIVE:req.status());return Views.product(p);}
    private Product toProduct(Api.ProductRequest req,String existingImage){Category c=categories.findById(req.categoryId()).orElseThrow(()->new ResponseStatusException(HttpStatus.BAD_REQUEST,"Category not found"));if(req.discountPrice()!=null&&req.discountPrice().compareTo(req.price())>0)throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Discount price cannot exceed the regular price");String image=req.imageUrl()==null||req.imageUrl().isBlank()?existingImage:req.imageUrl().trim();if(image!=null&&!image.startsWith("/uploads/")&&!image.startsWith("https://")&&!image.startsWith("http://"))throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Image URL must use HTTPS or an uploaded image path");return new Product(req.name().trim(),req.description().trim(),req.price(),req.discountPrice(),req.brand(),image,req.stock(),c);}
    @Transactional public Api.ProductView changeStatus(UUID id,ProductStatus status){Product p=products.findById(id).orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND,"Product not found"));p.update(p.getName(),p.getDescription(),p.getPrice(),p.getDiscountPrice(),p.getBrand(),p.getImageUrl(),p.getStock(),p.getCategory(),status);return Views.product(p);}
    @Transactional public Api.ProductView uploadImage(UUID id,MultipartFile file){Product p=products.findById(id).orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND,"Product not found"));if(file==null||file.isEmpty()||file.getSize()>5*1024*1024)throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Choose an image up to 5 MB");try{byte[] bytes=file.getBytes();String extension=extension(bytes);String filename=UUID.randomUUID()+extension;Files.createDirectories(uploadPath);Files.write(uploadPath.resolve(filename),bytes,StandardOpenOption.CREATE_NEW);p.update(p.getName(),p.getDescription(),p.getPrice(),p.getDiscountPrice(),p.getBrand(),"/uploads/"+filename,p.getStock(),p.getCategory(),p.getStatus());return Views.product(p);}catch(IOException e){throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR,"Image could not be stored");}}
    private String extension(byte[] b){if(b.length>=8&&(b[0]&255)==137&&b[1]==80&&b[2]==78&&b[3]==71)return ".png";if(b.length>=3&&(b[0]&255)==255&&(b[1]&255)==216&&(b[2]&255)==255)return ".jpg";if(b.length>=12&&b[0]=='R'&&b[1]=='I'&&b[2]=='F'&&b[3]=='F'&&b[8]=='W'&&b[9]=='E'&&b[10]=='B'&&b[11]=='P')return ".webp";throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Only PNG, JPEG, and WebP image files are accepted");}
}
