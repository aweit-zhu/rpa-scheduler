package com.aweit.rpa.domain;

public enum RobotType {

    SUPPLIER_ORDER_IMPORT("供應商訂單下載與匯入"),
    WEBSITE_HEALTH_CHECK("網站健康檢查");

    private final String label;

    RobotType(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
