package com.aweit.rpa.service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/** 解析供應商的訂單 CSV：訂單編號,訂單日期,品項,數量,金額,交期 */
public final class OrderCsvParser {

    private static final String HEADER = "訂單編號,訂單日期,品項,數量,金額,交期";

    private OrderCsvParser() {
    }

    public static List<Row> parse(String content) {
        String text = content.startsWith("﻿") ? content.substring(1) : content;
        String[] lines = text.split("\\r?\\n");
        if (lines.length == 0 || !lines[0].trim().equals(HEADER)) {
            throw new IllegalArgumentException("CSV 格式不符，第一行應為：" + HEADER);
        }
        List<Row> rows = new ArrayList<>();
        for (int i = 1; i < lines.length; i++) {
            String line = lines[i].trim();
            if (line.isEmpty()) {
                continue;
            }
            String[] f = line.split(",", -1);
            if (f.length != 6) {
                throw new IllegalArgumentException("第 %d 行欄位數不正確：%s".formatted(i + 1, line));
            }
            try {
                rows.add(new Row(f[0], LocalDate.parse(f[1]), f[2], Integer.parseInt(f[3]), new BigDecimal(f[4]),
                        LocalDate.parse(f[5])));
            } catch (RuntimeException e) {
                throw new IllegalArgumentException("第 %d 行資料格式錯誤：%s".formatted(i + 1, line), e);
            }
        }
        return rows;
    }

    public record Row(String orderNo, LocalDate orderDate, String item, int quantity, BigDecimal amount,
            LocalDate dueDate) {
    }
}
