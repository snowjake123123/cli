package com.huake.erp.fms.vo.req;

import com.huake.erp.model.base.validation.SubmitGroup;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.constraints.NotNull;
import java.math.BigDecimal;

/**
 * 进项发票 修改 基本信息入参对象
 *
 * @author jiangzc
 * @since 2023-06-28
 */
@Getter
@Setter
@ToString
@ApiModel("进项发票 修改 基本信息入参对象")
public class FmsInputInvoiceBaseUpdateVo {

    @ApiModelProperty("主键id")
    @NotNull(message = "{NotNull.FmsInputInvoiceBaseUpdateVo.invoiceId}")
    private Long invoiceId;
    
    @ApiModelProperty("审核状态")
    private Integer flowState;
    
    @ApiModelProperty("流程id")
    private Long instanceId;
    /**
     * 发票类型 0增值税普通发票 1增值税专用发票
     */
    @ApiModelProperty("发票类型 0增值税普通发票 1增值税专用发票")
    @NotNull(groups = SubmitGroup.class, message = "{NotNull.FmsInputInvoiceBaseUpdateVo.billType}")
    private Integer billType;

    /**
     * 业务伙伴
     */
    @ApiModelProperty("业务伙伴")
    private String businessPartner;

    /**
     * 备注
     */
    @ApiModelProperty("备注")
    private String remark;


    @ApiModelProperty("待收票金额合计")
    private BigDecimal pendingAmountSum;

    @ApiModelProperty("费用总额")
    private BigDecimal costAmountSum;

    @ApiModelProperty("价税总计")
    private BigDecimal totalPriceTax;

    @ApiModelProperty("税额")
    private BigDecimal taxAmountSum;

    @ApiModelProperty("价税总额")
    private BigDecimal totalPriceCostTax;
}
