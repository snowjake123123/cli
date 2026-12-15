package com.huake.erp.fms.vo.resp;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.huake.erp.model.system.vo.resp.BizFileResp;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;
import java.math.BigDecimal;
import java.util.Date;
import java.util.List;

/**
 * @author jiangzc
 * @since 2026-08-13
 */
@Getter
@Setter
@ApiModel(value = "选择发票弹窗返回VO")
public class FmsInvoiceStubSelectRespVo implements Serializable {


    @ApiModelProperty(value = "发票存根ID，勾选回传主键")
    private Long invoiceStubId;

    @ApiModelProperty(value = "发票号码")
    private String invoiceNum;

    @ApiModelProperty(value = "开票日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date invoiceDate;

    @ApiModelProperty(value = "开票人")
    private String drawerName;

    @ApiModelProperty(value = "销售方名称")
    private String sellerName;

    @ApiModelProperty(value = "购买方名称")
    private String buyerName;

    @ApiModelProperty(value = "价税合计")
    private BigDecimal totalAmount;

    @ApiModelProperty(value = "未核销金额")
    private BigDecimal unwrittenOffAmount;

    @ApiModelProperty("发票文件")
    private List<BizFileResp> fileResp;
}
