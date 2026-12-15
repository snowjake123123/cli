package com.huake.erp.fms.vo.resp;


import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

import java.io.Serializable;

/**
 * 开票通知单分页列表源单对象
 *
 * @author kimi
 * @since 2023-06-10
 */
@Setter
@Getter
@ToString
@ApiModel(value = "FmsInvoiceNotificationSourceOrderPageVo", description = "开票通知单分页列表源单对象")
@NoArgsConstructor
public class FmsInvoiceNotificationSourceOrderPageVo implements Serializable {
    private static final long serialVersionUID = -20484939104278656L;

    private Long invoiceId;
    /**
     * 源单id
     */
    @ApiModelProperty("源单id")
    private Long sourceOrderId;
    /**
     * 源单编号
     */
    @ApiModelProperty("源单编号")
    private String sourceOrderCode;
    /**
     * 采购类型
     */
    @ApiModelProperty("采购类型：0：出口采购 1：内销采购 2：库存采购 3：其他采购")
    private Integer purchaseType;
    /**
     * 源制单人名称
     */
    @ApiModelProperty("源制单人名称")
    private String sourceCreateName;

}

