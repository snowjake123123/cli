package com.huake.erp.fms.vo.resp;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;
import java.math.BigDecimal;
import java.util.Date;

/**
 * 发票存根+核销明细扁平DTO，数据库JOIN查询接收，仅内部组装使用，不对外返回前端
 * @author jiangzc
 * @since 2026-08-13
 */
@Data
public class FmsOutputInvoiceStubFlatDTO {

    // ========== 发票存根主表字段 ==========
    private Long invoiceStubId;

    private String invoiceNo;

    private String buyerName;

    private String sellerName;

    private BigDecimal totalAmount;

    private BigDecimal unWriteOffAmount;

    // ========== 核销明细字段（INNER JOIN，不会为null） ==========
    private Long writeOffDetailId;

    private Long sourceOrderId;

    private String sourceOrderCode;

    private Integer sourceOrderType;

    private BigDecimal writeOffAmount;

    private String writeOffUser;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date writeOffTime;
}
