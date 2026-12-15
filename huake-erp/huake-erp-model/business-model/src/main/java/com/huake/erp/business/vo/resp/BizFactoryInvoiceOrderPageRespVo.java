package com.huake.erp.business.vo.resp;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.huake.erp.business.entity.BizOrderTransPlan;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.util.Date;
import java.util.List;

/**
 * 工厂发货单列表响应实体类
 *
 * @author jiangzc
 * @since 2023-04-03
 */
@Getter
@Setter
@ToString
@ApiModel("工厂发货单列表响应实体类")
public class BizFactoryInvoiceOrderPageRespVo {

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
     * 创建人名称
     */
    @ApiModelProperty(value = "创建人名称")
    private String createName;

    /**
     * 供应商名称
     */
    @ApiModelProperty(value = "供应商名称")
    private String supplierName;
    private Long supplierId;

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
     * 制单人id
     */
    @ApiModelProperty(value = "制单人id")
    private Long preparedBy;
    /**
     * 制单人名称
     */
    @ApiModelProperty(value = "制单人名称")
    private String preparedName;
    /**
     * 协作人id
     */
    @ApiModelProperty(value = "协作人id")
    private Long cooperationBy;
    /**
     * 创建人id
     */
    @ApiModelProperty(value = "创建人id")
    private Long createBy;

    /**
     * 协作人名称
     */
    @ApiModelProperty(value = "协作人名称")
    private String cooperationName;

    @ApiModelProperty("分管人名称")
    private String chargeUserNames;
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date createTime;

    @ApiModelProperty("审核状态")
    private Integer flowState;

    @ApiModelProperty(value = "运输单号")
    private List<BizOrderTransPlan> transPlanList;

    @ApiModelProperty("跟单员id")
    private Long followerId;

    @ApiModelProperty("跟单员")
    private String followerName;
}
