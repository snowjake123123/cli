package com.huake.erp.business.vo.resp;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.math.BigDecimal;
import java.util.Date;

/**
 * 生产任务单详情-基础信息返回对象
 *
 * @author jiangzc
 * @since 2023-04-04
 */

@Getter
@Setter
@ToString
@ApiModel("生产任务单详情-基础信息返回对象")
public class BizProductionOrderBaseDetailRespVo {

    @ApiModelProperty(value = "主键id")
    private Long id;

    /**
     * 流程id
     */
    @ApiModelProperty(value = "流程id")
    private Long instanceId;

    /**
     * 单据编号
     */
    @ApiModelProperty(value = "单据编号")
    private String orderCode;

    /**
     * 单据日期
     */
    @ApiModelProperty(value = "单据日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date orderTime;

    /**
     * 单据状态：1未完成 2执行中 3已完成 4已作废
     */
    @ApiModelProperty(value = "单据状态：1未完成 2执行中 3已完成 4已作废")
    private Integer orderStatus;

    /**
     * 审核状态
     */
    @ApiModelProperty(name = "审核状态")
    private Integer approvalStatus;

    /**
     * 源单类型
     */
    @ApiModelProperty(value = "源单类型编号")
    private Integer saleType;

    @ApiModelProperty(value = "销售订单Id")
    private Long saleId;

    @ApiModelProperty(value = "销售订单编号")
    private String saleCode;
    
    @ApiModelProperty(value = "销售订单制单人Id")
    private Long saleCreateBy;
    
    @ApiModelProperty(value = "销售订单制单人名称")
    private String saleCreateName;

    /**
     * 源单类型：
     */
    @ApiModelProperty(value = "源单类型")
    private String sourceOrderTypeName;
    /**
     * 源单id
     */
    @ApiModelProperty(value = "源单编号")
    private Long sourceOrderId;

    /**
     * 源单编号
     */
    @ApiModelProperty(value = "源单编号")
    private String sourceOrderCode;

    /**
     * 源制单人名称
     */
    @ApiModelProperty(value = "源制单人名称")
    private String sourcePreparedName;

    /**
     * 客户Id
     */
    @ApiModelProperty(value = "客户Id")
    private Long customerId;

    /**
     * 客户编码
     */
    @ApiModelProperty(value = "客户编码")
    private String customerCode;

    /**
     * 生产部门
     */
    @ApiModelProperty(value = "生产部门Id")
    private Long deptId;

    /**
     * 生产部门
     */
    @ApiModelProperty(value = "生产部门")
    private String deptName;

    @ApiModelProperty(value = "费用金额")
    private BigDecimal totalCostAmount;

    /**
     * 预计交货日期
     */
    @ApiModelProperty(value = "预计交货日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date estimatedDeliveryDate;

    /**
     * 创建人名称
     */
    @ApiModelProperty(value = "创建人名称")
    private String createName;

    /**
     * 创建人id
     */
    @ApiModelProperty(value = "创建人id")
    private Long createBy;
    /**
     * 制单人id
     */
    @ApiModelProperty("制单人id")
    private Long preparedBy;

    @ApiModelProperty("制单人名称")
    private String preparedName;
    
    @ApiModelProperty("协作人名称")
    private String cooperationName;
    /**
     * 协作人id
     */
    @ApiModelProperty("协作人id")
    private Long cooperationBy;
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

    @ApiModelProperty("冻结状态 false 未冻结，true 冻结")
    private Boolean orderFreezeStatus;
    
    @ApiModelProperty("创建时间")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date createTime;

    @ApiModelProperty("来源 0 新建 1 自动生成")
    private Integer source;
}
