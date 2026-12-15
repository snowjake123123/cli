package com.huake.erp.fms.service.customs;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 单张电子报关单保存结果。
 *
 * @author sunxk
 * @since 2026-09-08
 */
@Getter
@AllArgsConstructor
public class FmsTaxRefundCustomsSaveResult {
    private Long declarationId;
    private int matchStatus;
    private boolean matchException;
}
