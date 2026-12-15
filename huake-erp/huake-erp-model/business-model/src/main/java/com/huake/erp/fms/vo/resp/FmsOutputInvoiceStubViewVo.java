package com.huake.erp.fms.vo.resp;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.huake.erp.model.system.vo.resp.BizFileResp;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.util.Date;
import java.util.List;

/**
 * @author jiangzc
 * @since 2026-08-11
 */

@Data
@ApiModel(value = "FmsOutputInvoiceStubVo", description = "销项发票-发票存根")
public class FmsOutputInvoiceStubViewVo {

    @ApiModelProperty(value = "发票存根id")
    private Long invoiceStubId;

    @ApiModelProperty(value = "发票号码")
    private String invoiceNum;

    @ApiModelProperty(value = "购买方名称")
    private String buyerName;

    @ApiModelProperty(value = "销售方名称")
    private String sellerName;

    /**
     * 存根票面价税合计，固定 CNY，不随组织本位币切换。
     */
    @ApiModelProperty(value = "价税合计（CNY）")
    private BigDecimal totalAmount;

    @ApiModelProperty("发票文件")
    private List<BizFileResp> fileResp;

    @ApiModelProperty(value = "未核销金额")
    private BigDecimal unwrittenOffAmount;

    /**
     * 本单存根核销金额，固定 CNY，与顶部本位币开票统计独立。
     */
    @ApiModelProperty(value = "本单核销金额（CNY）")
    private BigDecimal currentWriteOffAmount;

    @ApiModelProperty(value = "核销人")
    private String writeOffUser;

    @ApiModelProperty(value = "核销时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date writeOffTime;

    @ApiModelProperty(value = "状态：0 正常， 1 已红冲")
    private Integer status = 0;

    @ApiModelProperty("核销明细")
    private List<FmsInvoiceStubWriteOffItem> writeOffSaveDTOs;

    @Getter
    @Setter
    public static class FmsInvoiceStubWriteOffItem {
        @ApiModelProperty("核销明细ID")
        private Long writeOffDetailId;

        @ApiModelProperty("关联单据ID")
        private Long sourceOrderId;

        @ApiModelProperty("关联单据编号（页面回显）")
        private String sourceOrderCode;

        @ApiModelProperty("关联单据类型")
        private Integer sourceOrderType;

        @ApiModelProperty("核销金额")
        private BigDecimal writeOffAmount;

        @ApiModelProperty(value = "核销人")
        private String writeOffUser;

        @ApiModelProperty(value = "核销时间")
        @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
        private Date writeOffTime;

    }
}
