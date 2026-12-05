package com.brickkiln.management.inventory.service;
import com.brickkiln.management.common.PagedResponse;
import com.brickkiln.management.inventory.entity.InventoryLocation;
import com.brickkiln.management.inventory.repository.InventoryLocationRepository;
import lombok.RequiredArgsConstructor; import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page; import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
@Slf4j @Service @RequiredArgsConstructor
public class InventoryLocationService {
    private final InventoryLocationRepository repo;
    @Transactional(readOnly=true)
    public PagedResponse<InventoryLocation> list(Pageable p) {
        Page<InventoryLocation> page = repo.findAll(p);
        return new PagedResponse<>(page.getContent(), page.getNumber(), page.getSize(), page.getTotalElements(), page.getTotalPages(), page.isLast(), page.isFirst());
    }
}
