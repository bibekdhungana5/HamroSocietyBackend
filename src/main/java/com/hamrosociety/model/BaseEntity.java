package com.hamrosociety.common.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.UuidGenerator;

import java.time.LocalDateTime;
import java.util.UUID;

/** Every entity extends this: UUIDv7 primary key (BINARY(16)) + audit timestamps (UTC). */
@Getter @Setter
@MappedSuperclass
public abstract class BaseEntity {

    @Id
    @UuidGenerator(algorithm = UuidV7Generator.class)
    @Column(columnDefinition = "BINARY(16)", updatable = false, nullable = false)
    private UUID id;

    @Column(name = "created_at", updatable = false, insertable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at", insertable = false, updatable = false)
    private LocalDateTime updatedAt;
}
