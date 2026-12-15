package com.huake.erp.edm.marketing.exhibition.ocr.model;

import lombok.Data;

import java.math.BigDecimal;

/**
 * 统一名片 OCR 联系人结果。
 *
 * @author Codex
 * @since 2026-07-07
 */
@Data
public class BusinessCardOcrContactResult {

    private String name;

    private String position;

    private String mobile;

    private String telephone;

    private String email;

    private BigDecimal confidence;
}
