package com.aweit.rpa.repository;

import java.util.List;

import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import com.aweit.rpa.domain.SupplierOrder;

public interface SupplierOrderRepository extends JpaRepository<SupplierOrder, Long> {

    boolean existsByOrderNo(String orderNo);

    List<SupplierOrder> findAllByOrderByIdDesc(Pageable pageable);
}
