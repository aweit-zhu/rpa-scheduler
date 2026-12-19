package com.aweit.rpa.supplier;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import org.springframework.stereotype.Component;

/** 產生模擬供應商網站的訂單：同一天每次產生的內容都一樣，隔天換一批 */
@Component
public class SupplierOrderGenerator {

    private static final DateTimeFormatter NO_DATE = DateTimeFormatter.BASIC_ISO_DATE;

    private static final List<Item> ITEMS = List.of(
            new Item("不鏽鋼螺絲 M3×10（100 入）", 180),
            new Item("深溝滾珠軸承 6202", 95),
            new Item("工業電源供應器 24V 5A", 1450),
            new Item("鋁擠型 2020（1 米）", 260),
            new Item("近接感測器 PNP 常開", 680),
            new Item("步進馬達 NEMA17", 890),
            new Item("氣壓缸 SC32×100", 1320),
            new Item("端子台 10P", 75),
            new Item("工業用 PLC 擴充模組", 5200),
            new Item("防靜電包裝袋（50 入）", 120));

    public List<Order> ordersOf(LocalDate date) {
        Random random = new Random(date.toEpochDay());
        int count = 6 + random.nextInt(7);
        List<Order> orders = new ArrayList<>(count);
        for (int i = 1; i <= count; i++) {
            Item item = ITEMS.get(random.nextInt(ITEMS.size()));
            int quantity = (1 + random.nextInt(20)) * 5;
            orders.add(new Order(
                    "PO%s-%03d".formatted(date.format(NO_DATE), i),
                    date,
                    item.name(),
                    quantity,
                    BigDecimal.valueOf((long) item.unitPrice() * quantity),
                    date.plusDays(3 + random.nextInt(12))));
        }
        return orders;
    }

    private record Item(String name, int unitPrice) {
    }

    public record Order(String orderNo, LocalDate orderDate, String item, int quantity, BigDecimal amount,
            LocalDate dueDate) {
    }
}
