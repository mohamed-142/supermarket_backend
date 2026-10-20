package com.supermarket.supplier.entity;

import com.supermarket.common.entity.BaseEntity;
import com.supermarket.common.util.LocalizedName;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** Someone goods are received from. Deactivated, never deleted, so past deliveries keep their supplier. */
@Entity
@Table(name = "suppliers")
@Getter
@Setter
@NoArgsConstructor
public class Supplier extends BaseEntity {

    @Column(nullable = false, length = 150)
    private String nameAr;

    @Column(length = 150)
    private String nameEn;

    @Column(length = 150)
    private String companyName;

    @Column(length = 20)
    private String mobile;

    /** Key of the supplier's photo in file storage; null when there is none. */
    @Column(length = 255)
    private String profileImageKey;

    @Column(nullable = false)
    private Boolean isActive = Boolean.TRUE;

    /**
     * The built-in "New external supplier": deliveries from someone not saved yet are recorded under it,
     * with a note, and moved to the real supplier later. It cannot be changed or deactivated.
     */
    @Column(nullable = false, updatable = false)
    private Boolean isPlaceholder = Boolean.FALSE;

    /** Both names, for messages shown in the reader's language. */
    public LocalizedName localizedName() {
        return new LocalizedName(nameAr, nameEn);
    }
}
