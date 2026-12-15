package com.huake.erp.business.vo.req;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.huake.erp.model.base.validation.UpdateGroup;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.util.Date;

/**
 * 生产任务单基本信息修改实体类
 *
 * @author jiangzc
 * @since 2023-06-12
 */
@Getter
@Setter
@ToString(callSuper = true)
@ApiModel("生产任务单基本信息修改实体类")
public class BizProductionOrderBaseUpdateVo {


    @ApiModelProperty(value = "主键id")
    @NotNull(message = "{NotNull.BizProductionOrderBaseUpdateVo.id}", groups = {UpdateGroup.class})
    private Long id;

    @ApiModelProperty(value = "实例id")
    private Long instanceId;

    /**
     * 单据编号
     */
    @ApiModelProperty(value = "单据编号")
    private String orderCode;

    @ApiModelProperty(value = "单据日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date orderTime;

    @ApiModelProperty(value = "源单类型：12-内销订单, 13-出口订单")
    private Integer saleType;

    @ApiModelProperty(value = "销售订单Id")
    private Long saleId;

    @ApiModelProperty(value = "销售订单编号")
    private String saleCode;

    @ApiModelProperty(value = "销售订单制单人Id")
    private Long saleCreateBy;

    @ApiModelProperty(value = "销售订单制单人Id")
    private String saleCreateName;

    @ApiModelProperty(value = "客户id")
    private Long customerId;
    /**
     * 客户编码
     */
    @ApiModelProperty(value = "客户编码")
    private String customerCode;

    @ApiModelProperty(value = "源单id")
    private Long sourceOrderId;


    @ApiModelProperty(value = "源单编号")
    private String sourceOrderCode;


    @ApiModelProperty(value = "源制单人id")
    private Long sourcePreparedBy;


    @ApiModelProperty(value = "源制单人名称")
    private String sourcePreparedName;

    @ApiModelProperty(value = "部门id")
    private Long deptId;

    @ApiModelProperty(value = "生产部门")
    @NotNull(message = "{NotNull.BizProductionOrderBaseUpdateVo.deptName}")
    private String deptName;
    /**
     * 预计交货日期
     */
    @ApiModelProperty(value = "预计交货日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    @NotNull(message = "{NotNull.BizProductionOrderBaseUpdateVo.estimatedDeliveryDate}")
    private Date estimatedDeliveryDate;
    /**
     * 打印模板id
     */
    @ApiModelProperty(value = "打印模板id")
    private Long templateId;
    /**
     * 打印模板名称
     */
    @ApiModelProperty(value = "打印模板名称")
    private String templateName;
    /**
     * 订单备注
     */
    @ApiModelProperty(value = "订单备注")
    private String remark;

    @ApiModelProperty(value = "审核状态")
    private Integer flowStatus;

    @ApiModelProperty(value = "单据状态：1未完成 2执行中 3已完成 4已作废")
    private Integer orderStatus;

    @ApiModelProperty(value = "提交时间")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date submitDate;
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

    @ApiModelProperty("费用合计")
    private BigDecimal totalCostAmount;
}
