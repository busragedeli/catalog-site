package com.example.catalog.repository;

import com.example.catalog.entity.Product;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface ProductRepository extends JpaRepository<Product, Long> {

    Optional<Product> findBySku(String sku);

    @EntityGraph(attributePaths = {"images", "category"})
    @Query("select p from Product p where p.active = true order by p.id desc")
    List<Product> findAllActiveDetailed();

    @EntityGraph(attributePaths = {"images", "category"})
    @Query("""
            select distinct p
            from Product p
            left join p.category c
            where p.active = true
              and (
                    lower(p.name) like lower(concat('%', :keyword, '%'))
                 or lower(p.sku) like lower(concat('%', :keyword, '%'))
                 or lower(coalesce(p.brand, '')) like lower(concat('%', :keyword, '%'))
                 or lower(coalesce(c.name, '')) like lower(concat('%', :keyword, '%'))
              )
            order by p.id desc
            """)
    List<Product> searchActiveProducts(@Param("keyword") String keyword);

    @EntityGraph(attributePaths = {"images", "category"})
    @Query("select p from Product p where p.id = :id")
    Optional<Product> findDetailedById(@Param("id") Long id);

    @EntityGraph(attributePaths = {"images", "category"})
    @Query("select p from Product p where p.sku = :sku")
    Optional<Product> findDetailedBySku(@Param("sku") String sku);
}
