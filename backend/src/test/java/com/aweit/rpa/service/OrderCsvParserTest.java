package com.aweit.rpa.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.Test;

class OrderCsvParserTest {

    private static final String HEADER = "訂單編號,訂單日期,品項,數量,金額,交期\n";

    @Test
    void parsesRowsAndIgnoresBomAndBlankLines() {
        String csv = "﻿" + HEADER
                + "PO20261219-001,2026-12-19,深溝滾珠軸承 6202,10,950,2026-12-25\r\n"
                + "\n"
                + "PO20261219-002,2026-12-19,端子台 10P,5,375.50,2026-12-30\n";

        List<OrderCsvParser.Row> rows = OrderCsvParser.parse(csv);

        assertThat(rows).hasSize(2);
        assertThat(rows.get(0).orderNo()).isEqualTo("PO20261219-001");
        assertThat(rows.get(0).dueDate()).isEqualTo(LocalDate.of(2026, 12, 25));
        assertThat(rows.get(1).amount()).isEqualByComparingTo(new BigDecimal("375.50"));
    }

    @Test
    void rejectsUnexpectedHeader() {
        assertThatThrownBy(() -> OrderCsvParser.parse("no,date\nA,B\n"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("CSV 格式不符");
    }

    @Test
    void reportsLineNumberOfBadRow() {
        assertThatThrownBy(() -> OrderCsvParser.parse(HEADER + "PO1,2026-12-19,螺絲,十,100,2026-12-20\n"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("第 2 行");
    }
}
