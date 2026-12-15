package com.huake.erp.business.vo.resp.inq;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;

/**
 * 产品档案详情 -销售询价记录(新)
 *
 * @author xiaokang
 * @since 2026-01-12
 */
@Getter
@Setter
@ToString
@ApiModel("产品档案详情 -销售询价记录(新)")
public class InqSaleInquiryRecordVo implements Serializable {

    @Serial
    private static final long serialVersionUID = -4275509235786211675L;

    @ApiModelProperty("销售询价单主键id")
    private Long inquiryId;

    @ApiModelProperty("销售询价单号")
    private String sheetCode;

    @ApiModelProperty("采购询价单主键id")
    private Long purInquiryId;

    @ApiModelProperty("采购询价单编号")
    private String purInquiryCode;

    @ApiModelProperty("询价日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date sheetTime;

    @ApiModelProperty("单据状态 0-咨询中 1-已完成")
    private Integer sheetStatus;

    @ApiModelProperty(value = "询价人id")
    private Long preparedBy;

    @ApiModelProperty(value = "询价人名称")
    private String preparedName;

    @ApiModelProperty(value = "报价状态 0-未报价、1-部分报价、2-已报价")
    private Integer quotationStatus;

    @ApiModelProperty(value = "报价次数")
    private Integer quotationCount;

    @ApiModelProperty("客户编码")
    private Long customerId;

    @ApiModelProperty("客户编码")
    private String customerCode;

    @ApiModelProperty(value = "所属国家id")
    private Integer countryId;

    @ApiModelProperty(value = "所属国家名称")
    private String countryName;

    @ApiModelProperty(value = "成交状态")
    private String dealStatus;

    @ApiModelProperty(value = "参与人字符串")
    private String participantStr;

//    @ApiModelProperty(value = "参与人")
//    private List<SysUserSimple> participantList;


}
