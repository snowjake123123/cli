package com.huake.erp.business.vo.resp;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.huake.erp.model.base.vo.PageVO;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.util.Date;

/**
 * 销售询价单列表响应实体类
 *
 * @author yuan.y
 * @version 1.0
 * @since 2023-02-23
 */
@Getter
@Setter
@ToString
@EqualsAndHashCode(callSuper = true)
@ApiModel("销售询价单列表响应实体类")
public class BizSaleInquirySheetPageVO extends PageVO {

    @Serial
    private static final long serialVersionUID = -2744022554790034074L;

    @ApiModelProperty("询价单主键id")
    private Long inquiryId;

    @ApiModelProperty("单据编号")
    private String sheetCode;

    @ApiModelProperty("单据日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date sheetTime;

    @ApiModelProperty("单据状态")
    private Integer sheetStatus;

    @ApiModelProperty("询价人")
    private Long preparedBy;

    @ApiModelProperty("询价人姓名")
    private String preparedName;

    @ApiModelProperty("报价次数")
    private Integer quotationTimes;

    @ApiModelProperty("客户ID")
    private Long customerId;

    @ApiModelProperty("客户名称")
    private String customerName;

    @ApiModelProperty("客户编码")
    private String customerCode;

    @ApiModelProperty("分管人ID集合")
    private String chargeUserIds;

    @ApiModelProperty("客户分管人")
    private String customerManager;

    @ApiModelProperty("国家")
    private String countryName;

    @ApiModelProperty("成交状态")
    private String dealStatus;

    @ApiModelProperty("跟进状态")
    private String traceStatus;

    @ApiModelProperty("跟进状态名称 字典值 sys_dict_data")
    private String traceStatusName;

    @ApiModelProperty("客户等级")
    private String customerLevel;

    @ApiModelProperty("客户类型")
    private String customerType;

    @ApiModelProperty("客户类型名称")
    private String customerTypeName;

    @ApiModelProperty("业务类型")
    private String businessType;

    @ApiModelProperty("业务类型名称")
    private String businessName;

    @ApiModelProperty("接收人姓名")
    private String receivedName;

    @ApiModelProperty("协作人ID")
    private Long cooperationBy;

    @ApiModelProperty("协作人姓名")
    private String cooperationName;

    @ApiModelProperty("创建人ID")
    private Long createBy;

    @ApiModelProperty("创建人姓名")
    private String creatorName;

    @ApiModelProperty("创建时间")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date createTime;

    @ApiModelProperty("可否跳转到客户")
    private Boolean jumpToCustomer = Boolean.TRUE;
}
