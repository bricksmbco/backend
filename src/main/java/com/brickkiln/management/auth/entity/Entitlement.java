package com.brickkiln.management.auth.entity;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import com.brickkiln.management.common.entity.BaseEntity;
import jakarta.persistence.*;

@Entity
@Table(name = "entitlements")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Entitlement extends BaseEntity {
    @Column(name = "code", nullable = false, unique = true)
    private String code;

    @Column(name = "description")
    private String description;

    @Column(name = "module")
    private String module;

    @Column(name = "active", nullable = false)
    @Builder.Default
    private boolean active = true;
}