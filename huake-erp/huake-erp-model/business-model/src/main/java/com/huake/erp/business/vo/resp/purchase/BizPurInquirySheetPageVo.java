package com.huake.erp.business.vo.resp.purchase;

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
 * 采购询价单列表响应实体类
 *
 * @author xiaokang
 * @since 2025-02-19
 */
@Getter
@Setter
@ToString
@ApiModel("采购询价单列表响应实体类")
public class BizPurInquirySheetPageVo implements Serializable {

    @Serial
    private static final long serialVersionUID = -2744022554790034074L;

    @ApiModelProperty("询价单主键id")
    private Long inquiryId;

    @ApiModelProperty("单据日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date sheetTime;

    @ApiModelProperty("单据编号")
    private String sheetCode;

    @ApiModelProperty("单据状态")
    private Integer sheetStatus;

    @ApiModelProperty("询价人/制单人")
    private Long preparedBy;

    @ApiModelProperty("询价人/制单人姓名")
    private String preparedName;

    @ApiModelProperty("报价状态")
    private Integer quotationStatus;

    @ApiModelProperty("协作人")
    private Long cooperationBy;

    @ApiModelProperty("协作人姓名")
    private String cooperationName;

    @ApiModelProperty("创建人id")
    private Long createBy;

    @ApiModelProperty("创建人姓名")
    private String createName;

    @ApiModelProperty("备注")
    private String needDescription;

    @ApiModelProperty("创建日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date createTime;
}
