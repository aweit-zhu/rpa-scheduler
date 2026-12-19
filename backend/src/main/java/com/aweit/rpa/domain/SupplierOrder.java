package com.aweit.rpa.domain;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/** 機器人從供應商網站下載並匯入的訂單 */
@Entity
@Table(name = "supplier_order")
public class SupplierOrder {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 40)
    private String orderNo;

    private LocalDate orderDate;

    private String item;

    private int quantity;

    @Column(precision = 12, scale = 2)
    private BigDecimal amount;

    private LocalDate dueDate;

    private Instant importedAt;

    /** 由哪一次執行匯入 */
    private Long runId;

    protected SupplierOrder() {
    }

    public SupplierOrder(String orderNo, LocalDate orderDate, String item, int quantity, BigDecimal amount,
            LocalDate dueDate, Long runId) {
        this.orderNo = orderNo;
        this.orderDate = orderDate;
        this.item = item;
        this.quantity = quantity;
        this.amount = amount;
        this.dueDate = dueDate;
        this.runId = runId;
        this.importedAt = Instant.now();
    }

    public Long getId() {
        return id;
    }

    public String getOrderNo() {
        return orderNo;
    }

    public LocalDate getOrderDate() {
        return orderDate;
    }

    public String getItem() {
        return item;
    }

    public int getQuantity() {
        return quantity;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public LocalDate getDueDate() {
        return dueDate;
    }

    public Instant getImportedAt() {
        return importedAt;
    }

    public Long getRunId() {
        return runId;
    }
}
