package com.huake.erp.crm.vo.resp;

import lombok.Getter;
import lombok.Setter;

/**
 * 重复客户扫描明细
 *
 * @author lwk
 * @since 2026-05-12
 */
@Getter
@Setter
public class CrmDuplicateCustomerScanItemVo {

    /**
     * 冲突字段编码
     */
    private String fieldCode;

    /**
     * 冲突值
     */
    private String conflictValue;

    /**
     * 客户ID
     */
    private Long customerId;
}
