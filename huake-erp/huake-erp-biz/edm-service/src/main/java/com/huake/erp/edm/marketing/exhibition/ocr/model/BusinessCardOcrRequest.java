package com.huake.erp.edm.marketing.exhibition.ocr.model;

import lombok.Data;

/**
 * 统一名片 OCR 请求。
 *
 * @author Codex
 * @since 2026-07-07
 */
@Data
public class BusinessCardOcrRequest {

    /** 同一组织、文件及语言的识别重试共用幂等键。 */
    private String requestId;

    private Long cardFileId;

    private String fileName;

    private String fileExt;

    private String mimeType;

    private String imageUrl;
}
