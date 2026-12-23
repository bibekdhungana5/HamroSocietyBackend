package com.hamrosociety.repository;

import com.hamrosociety.enums.SocietyStatus;
import com.hamrosociety.model.Society;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface SocietyRepository extends JpaRepository<Society, UUID> {

    List<Society> findByStatus(SocietyStatus status);

    List<Society> findByRequestedById(UUID userId);
}
