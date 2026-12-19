package com.aweit.rpa.service;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.aweit.rpa.domain.SupplierOrder;
import com.aweit.rpa.repository.SupplierOrderRepository;

@Service
public class OrderImportService {

    private final SupplierOrderRepository orderRepository;

    public OrderImportService(SupplierOrderRepository orderRepository) {
        this.orderRepository = orderRepository;
    }

    /** 匯入 CSV，訂單編號已存在的略過，所以同一天重複執行也不會重複匯入 */
    @Transactional
    public ImportResult importCsv(Path csv, Long runId) throws IOException {
        List<OrderCsvParser.Row> rows = OrderCsvParser.parse(Files.readString(csv, StandardCharsets.UTF_8));
        int imported = 0;
        for (OrderCsvParser.Row row : rows) {
            if (orderRepository.existsByOrderNo(row.orderNo())) {
                continue;
            }
            orderRepository.save(new SupplierOrder(row.orderNo(), row.orderDate(), row.item(), row.quantity(),
                    row.amount(), row.dueDate(), runId));
            imported++;
        }
        return new ImportResult(rows.size(), imported);
    }

    public record ImportResult(int processed, int imported) {
    }
}
