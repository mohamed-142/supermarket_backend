package com.supermarket.category.repository;

import com.supermarket.category.entity.Category;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CategoryRepository extends JpaRepository<Category, Long> {

    boolean existsByNameAr(String nameAr);

    boolean existsByNameArAndIdNot(String nameAr, Long id);

    boolean existsByNameEn(String nameEn);

    boolean existsByNameEnAndIdNot(String nameEn, Long id);
}
