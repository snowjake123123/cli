package com.huake.erp.edm.marketing.exhibition.ocr.model;

import lombok.Data;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/**
 * 统一名片 OCR 结果。
 *
 * @author Codex
 * @since 2026-07-07
 */
@Data
public class BusinessCardOcrRawResult {

    private String provider;

    private String ocrStatus;

    private BigDecimal confidence;

    private String rawText;

    private String rawJson;

    private String companyName;

    private String companyWebsite;

    private String companyAddress;

    private List<BusinessCardOcrContactResult> contacts = new ArrayList<>();
}
