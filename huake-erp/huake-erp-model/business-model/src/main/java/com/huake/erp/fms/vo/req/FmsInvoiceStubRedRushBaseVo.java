package com.huake.erp.fms.vo.req;

import com.baomidou.mybatisplus.annotation.FieldStrategy;
import com.baomidou.mybatisplus.annotation.TableField;
import com.huake.erp.model.base.annotation.BigDecimalCustomize;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.constraints.NotNull;
import javax.validation.constraints.Size;
import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 发票存根红冲VO
 *
 * @author jiangzc
 * @since 2026-08-26
 */
@Setter
@Getter
@ToString
@ApiModel(value = "FmsInvoiceStubRedRushBaseVo", description = "发票存根红冲VO")
public class FmsInvoiceStubRedRushBaseVo implements Serializable {

    private static final long serialVersionUID = 1L;

    @ApiModelProperty("关联正数发票id")
    @NotNull(message = "{NotNull.FmsInvoiceStub.relatedPositiveInvoiceId}")
    private Long relatedPositiveInvoiceId;

    @ApiModelProperty("关联正数发票号码")
    @Size(max = 30, message = "{Size.FmsInvoiceStub.relatedPositiveInvoiceNum}")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private String relatedPositiveInvoiceNum;

    @ApiModelProperty("所选负数发票id")
    private Long selectNegativeInvoiceId;

    @ApiModelProperty("负票发票号码")
    private String invoiceNum;

    @ApiModelProperty("金额不含税合计")
    @BigDecimalCustomize(scale = 2)
    private BigDecimal amountWithoutTax;

    @ApiModelProperty("税额合计")
    @BigDecimalCustomize(scale = 2)
    private BigDecimal taxAmount;

    @ApiModelProperty(value = "负票价税合计")
    @BigDecimalCustomize(scale = 2)
    private BigDecimal totalAmount;

    @ApiModelProperty("红冲原因")
    private String redRushReason;

    @ApiModelProperty("发票原件MD5，仅用于去重和展示，文件关系由统一文件关系表维护")
    private String invoiceFileMd5;

    @ApiModelProperty("发票原件文件名快照")
    private String invoiceFileName;

    @ApiModelProperty("发票原件后缀快照：pdf/ofd/xml")
    private String invoiceFileSuffix;

}
