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
 * @since 2026-08-29
 */
@Data
@ApiModel(value = "FmsInputInvoiceStubEditVo", description = "进项发票-发票存根(编辑)")
public class FmsInputInvoiceStubEditVo {

    @ApiModelProperty(value = "发票存根id")
    private Long invoiceStubId;

    @ApiModelProperty(value = "发票号码")
    private String invoiceNo;

    @ApiModelProperty(value = "销售方名称")
    private String sellerName;

    @ApiModelProperty(value = "价税合计")
    private BigDecimal totalAmount;

    @ApiModelProperty(value = "未核销金额")
    private BigDecimal unWriteOffAmount;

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

        @ApiModelProperty("核销人")
        private String writeOffUser;

        @ApiModelProperty("核销时间")
        @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
        private Date writeOffTime;
    }
}
