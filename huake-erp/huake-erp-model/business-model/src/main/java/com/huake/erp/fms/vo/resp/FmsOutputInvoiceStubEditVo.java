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
public class FmsOutputInvoiceStubEditVo {

    @ApiModelProperty(value = "发票存根id")
    private Long invoiceStubId;

    @ApiModelProperty(value = "发票号码")
    private String invoiceNo;

    @ApiModelProperty(value = "购买方名称")
    private String buyerName;

    @ApiModelProperty(value = "价税合计")
    private BigDecimal totalAmount;

    @ApiModelProperty(value = "未核销金额")
    private BigDecimal unWriteOffAmount;

    @ApiModelProperty(value = "核销明细数量")
    private String writeOffDetailCount;

    @ApiModelProperty("发票文件")
    private List<BizFileResp> fileResp;

    @ApiModelProperty("核销明细")
    private List<FmsInvoiceStubWriteOffItem> writeOffSaveDTOs;

    @ApiModelProperty("明细核销总额")
    private BigDecimal itemTotalWriteOffAmount;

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
