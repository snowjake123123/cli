package com.huake.erp.business.vo.resp;

import com.alibaba.excel.annotation.ExcelIgnore;
import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.util.Date;

/**
 * 入库提醒单列表响应实体类
 *
 * @author
 * @since 2025-04-09
 */
@Getter
@Setter
@ToString
@ApiModel("入库提醒单列表响应实体类")
public class BizInventoryReminderOrderPageRespVo {

    @ApiModelProperty(value = "主键id")
    private Long noticeId;

    @ApiModelProperty(value = "单据编号")
    private String orderCode;
    /**
     * 单据日期
     */
    @ApiModelProperty(value = "单据日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date orderTime;

    /**
     * 预计到货日期
     */
    @ApiModelProperty(value = "预计到货日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date expectArrivalTime;
    /**
     * 制单人
     */
    @ApiModelProperty(value = "制单人名称")
    private String createName;

    /**
     * 供货商id
     */
    @ApiModelProperty("供货商id")
    private Long supplierId;

    /**
     * 供应商名称
     */
    @ApiModelProperty(value = "供应商名称")
    private String supplierName;
    /**
     * 承运商id
     */
    @ApiModelProperty("承运商id")
    private Long carrierId;
    /**
     * 承运商名称
     */
    @ApiModelProperty(value = "承运商名称")
    private String carrierName;
    /**
     * 运输方式
     */
    @ApiModelProperty(value = "运输方式")
    private String transportMode;
    /**
     * 物流单号
     */
    @ApiModelProperty(value = "物流单号")
    private String logisticsNum;

    /**
     * 源单id
     */
    @ApiModelProperty(value = "源单id")
    private Long sourceOrderId;
    /**
     * 源单编号
     */
    @ApiModelProperty(value = "源单编号")
    private String sourceOrderCode;
    /**
     * 源单类型
     */
    @ApiModelProperty(value = "源单类型")
    private String purchaseTypeName;
    /**
     * 源单类型
     */
    @ApiModelProperty(value = "源单类型")
    private Integer purchaseType;
    /**
     * 源制单人id
     */
    @ApiModelProperty(value = "源制单人id")
    private Long sourcePreparedBy;
    /**
     * 源制单人名称
     */
    @ApiModelProperty(value = "源制单人名称")
    private String sourcePreparedName;

    /**
     * 仓库接收人ids
     */
    @ApiModelProperty(value = "仓库接收人ids")
    private String recipientId;

    /**
     * 仓库接收人名称
     */
    @ApiModelProperty(value = "仓库接收人名称")
    private String recipientName;

    /**
     * 备注
     */
    @ApiModelProperty(value = "备注")
    private String remark;
    /**
     * 单据状态: 1 未完成 3 已完成'
     */
    @ApiModelProperty(value = "单据状态: 1 未完成 3 已完成 ")
    private Integer orderStatus;

    @ApiModelProperty("冻结状态 false 未冻结，true 冻结")
    private Boolean orderFreezeStatus;

    /**
     * 创建人id
     */
    @ExcelIgnore
    private Long createBy;

    @ApiModelProperty(value = "创建时间", hidden = true)
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date createTime;
    /**
     * 制单人id
     */
    @ApiModelProperty("制单人id")
    private Long preparedBy;

    @ApiModelProperty("制单人名称")
    private String preparedName;
    /**
     * 协作人id
     */
    @ApiModelProperty("协作人id")
    private Long cooperationBy;

    @ApiModelProperty("协作人名称")
    private String cooperationName;

    @ApiModelProperty("分管人名称")
    private String chargeUserNames;

    @ApiModelProperty("跟单员id")
    private Long followerId;

    @ApiModelProperty("跟单员")
    private String followerName;
}
