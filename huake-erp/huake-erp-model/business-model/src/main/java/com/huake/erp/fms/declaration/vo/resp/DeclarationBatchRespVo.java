package com.huake.erp.fms.declaration.vo.resp;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.huake.erp.fms.customs.vo.resp.CustomsRelatedDocumentSimpleRespVo;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.util.Date;
import java.util.List;

/**
 * 退税申报批次响应，列表行与详情头部共用。
 */
@Getter
@Setter
public class DeclarationBatchRespVo {

    @ApiModelProperty("主键ID")
    private Long id;

    @ApiModelProperty("申报批次号")
    private String batchNo;

    @ApiModelProperty("申报年月，格式yyyy-MM")
    private String taxPeriod;

    @ApiModelProperty("申报批次序号")
    private String batchSeq;

    @ApiModelProperty("申报人")
    private String declarationName;

    @ApiModelProperty("申报日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date declarationDate;

    @ApiModelProperty("批次核算币种")
    private String currency;

    @ApiModelProperty("预估退税总额")
    private BigDecimal estimatedRefundAmount;

    @ApiModelProperty("实际到账总额")
    private BigDecimal actualReceivedAmount;

    @ApiModelProperty("到账状态：0未到账、1部分到账、2全部到账")
    private Integer arrivalStatus;

    @ApiModelProperty("创建人ID")
    private Long createBy;

    @ApiModelProperty("创建时间")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date createTime;

    @ApiModelProperty("最后修改时间")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date updateTime;

    @ApiModelProperty("关联其他收款单列表")
    private List<CustomsRelatedDocumentSimpleRespVo> receipts;
}
