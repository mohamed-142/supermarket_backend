package com.supermarket.category.entity;

import com.supermarket.common.entity.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "categories")
@Getter
@Setter
@NoArgsConstructor
public class Category extends BaseEntity {

    /** Required for new and edited categories; null only on rows from before the Arabic name existed. */
    @Column(length = 100)
    private String nameAr;

    @Column(length = 100)
    private String nameEn;

    @Column(columnDefinition = "TEXT")
    private String description;
}
