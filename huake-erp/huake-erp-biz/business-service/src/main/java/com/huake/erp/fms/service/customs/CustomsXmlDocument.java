package com.huake.erp.fms.service.customs;

import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

/**
 * 电子报关 XML 的内存解析模型，不直接暴露给接口层。
 *
 * @author sunxk
 * @since 2026-09-07
 */
@Getter
@Setter
class CustomsXmlDocument {
    private String customsNo;
    private Date exportDate;
    private String contractNo;
    private String tradeType;
    private String tradeMode;
    private String transportName;
    private String inspectionNo;
    private String verificationNo;
    /**
     * 单个 Dec 解析失败时保留原因，确保同文件其他单据仍可处理。
     */
    private String parseError;
    private Fee freight = new Fee();
    private Fee insurance = new Fee();
    private Fee otherFee = new Fee();
    private List<Item> items = new ArrayList<>();

    @Getter
    @Setter
    static class Fee {
        private BigDecimal amount;
        private String type;
        private String currency;
    }

    @Getter
    @Setter
    static class Item {
        private String itemNo;
        private String hsCode;
        private String productName;
        private String currency;
        private BigDecimal amount;
        private BigDecimal declaredQuantity;
        private String declaredUnit;
        private BigDecimal firstQuantity;
        private String firstUnit;
        private BigDecimal secondQuantity;
        private String secondUnit;
    }
}
