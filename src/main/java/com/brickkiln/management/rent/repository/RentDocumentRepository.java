package com.brickkiln.management.rent.repository;

import com.brickkiln.management.rent.entity.RentDocument;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface RentDocumentRepository extends JpaRepository<RentDocument, Long> {
    List<RentDocument> findByRentRecordIdOrderByCreatedAtDesc(Long rentRecordId);
    Page<RentDocument> findByRentRecordIdOrderByCreatedAtDesc(Long rentRecordId, Pageable pageable);
    Optional<RentDocument> findById(Long id);
}
