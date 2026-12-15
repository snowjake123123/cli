package com.huake.erp.fms.entity;


import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import java.util.Date;

/**
 * 发票存根核销明细表(FmsInvoiceStubWriteOffDetail)实体类
 *
 * @author kimi
 * @since 2026-06-11
 */
@Setter
@Getter
@TableName(value = "fms_invoice_stub_write_off_detail")
@ApiModel(value = "FmsInvoiceStubWriteOffDetail", description = "发票存根核销明细表-实体类")
public class FmsInvoiceStubWriteOffDetail implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 核销明细ID
     */
    @TableId(value = "write_off_detail_id", type = IdType.ASSIGN_ID)
    @ApiModelProperty("核销明细ID")
    private Long writeOffDetailId;

    /**
     * 发票存根ID
     */
    @ApiModelProperty("发票存根ID")
    private Long invoiceStubId;

    /**
     * 关联发票类型：1进项发票 2销项发票
     */
    @ApiModelProperty("关联发票类型：1进项发票 2销项发票")
    private Integer sourceInvoiceType;

    /**
     * 关联进项或销项发票ID
     */
    @ApiModelProperty("关联进项或销项发票ID")
    private Long sourceInvoiceId;

    /**
     * 关联进项或销项发票单据编号
     */
    @ApiModelProperty("关联进项或销项发票单据编号")
    private String sourceInvoiceCode;

    /**
     * 源单ID
     */
    @ApiModelProperty("源单ID")
    private Long sourceOrderId;

    /**
     * 源单编号
     */
    @ApiModelProperty("源单编号")
    private String sourceOrderCode;

    /**
     * 源单类型
     */
    @ApiModelProperty("源单类型")
    private Integer sourceOrderType;

    /**
     * 源制单人ID
     */
    @ApiModelProperty("源制单人ID")
    private Long sourcePreparedBy;

    /**
     * 源制单人名称
     */
    @ApiModelProperty("源制单人名称")
    private String sourcePreparedName;

    /**
     * 源单金额
     */
    @ApiModelProperty("源单金额")
    private BigDecimal sourceAmount;

    /**
     * 交易币别
     */
    @ApiModelProperty("交易币别")
    private String currencyType;

    /**
     * 核销金额
     */
    @ApiModelProperty("核销金额")
    private BigDecimal writeOffAmount;

    @ApiModelProperty("核销人")
    private Long operatorId;

    @ApiModelProperty("核销人名称")
    private String operatorName;

    /**
     * 核销日期
     */
    @ApiModelProperty("核销日期")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date writeOffDate;

    /**
     * 核销明细幂等键：发票类型+发票ID+关联进项或销项发票ID+源单ID
     */
    @ApiModelProperty("核销明细幂等键：发票类型+发票ID+关联进项或销项发票ID+源单ID")
    private String idempotentKey;
    /**
     * 核销明细状态 1有效 2已反核销
     */
    @ApiModelProperty("核销明细状态 1有效 2已反核销")
    private Integer status;

    @ApiModelProperty("对冲关联原始核销明细ID，解绑生成的负向冲销记录填写，普通核销为null")
    private Long refWriteOffDetailId;

    @ApiModelProperty("对冲标记：0未对冲(业务可见) 1已成对对冲(业务查询过滤，界面不展示)")
    private Integer offsetFlag;

    @ApiModelProperty("组织ID")
    private Long orgId;

    @ApiModelProperty("租户ID")
    private Long tenantId;
}
