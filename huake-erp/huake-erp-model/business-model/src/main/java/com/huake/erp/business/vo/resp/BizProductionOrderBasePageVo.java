package com.huake.erp.business.vo.resp;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.huake.erp.common.entity.BizLabelRelation;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

/**
 * @author jiangzc
 * @since 2023-04-04
 */
@Getter
@Setter
@ToString
@ApiModel("生产任务单-基础信息返回对象")
public class BizProductionOrderBasePageVo {


    /**
     * 主键id
     */
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @ApiModelProperty(value = "主键id")
    private Long id;

    /**
     * 流程id
     */
    @ApiModelProperty(value = "流程id")
    private String instanceId;

    /**
     * 单据日期
     */
    @ApiModelProperty(value = "单据日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date orderTime;

    /**
     * 单据编号
     */
    @ApiModelProperty(value = "单据编号")
    private String orderCode;

    /**
     * 单据状态：1未完成 2执行中 3已完成 4已作废
     */
    @ApiModelProperty(value = "单据状态：1未完成 2执行中 3已完成 4已作废")
    private Integer orderStatus;

    /**
     * 创建人名称
     */
    @ApiModelProperty(value = "创建人名称")
    private String createName;
    
    @ApiModelProperty(value = "创建时间", hidden = true)
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date createTime;
    /**
     * 客户编码
     */
    @ApiModelProperty(value = "客户编码")
    private String customerCode;


    /**
     * 生产部门
     */
    @ApiModelProperty(value = "生产部门")
    private String deptName;

    /**
     * 预计交货日期
     */
    @ApiModelProperty(value = "预计交货日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date estimatedDeliveryDate;
    /**
     * 源单类型：1-内销订单, 2-出口订单
     */
    @ApiModelProperty(value = "源单类型：1-内销订单, 2-出口订单")
    private Integer saleType;

    @ApiModelProperty(value = "销售订单Id")
    private Long saleId;

    @ApiModelProperty(value = "销售订单编号")
    private String saleCode;

    @ApiModelProperty(value = "销售制单人id")
    private Long saleCreateBy;

    @ApiModelProperty(value = "销售制单人")
    private String saleCreateName;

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
     * 审核状态
     */
    @ApiModelProperty(name = "审核状态")
    private Integer approvalStatus;

    /**
     * 收款状态: 0 未收款 1 部分收款 2 已收款
     */
    @ApiModelProperty(value = "收款状态: 0 未收款 1 部分收款 2 已收款")
    private Integer receiptStatus;
    /**
     * 入库状态: 0 未入库 1 部分入库 2 已入库
     */
    @ApiModelProperty(value = "入库状态: 0 未入库 1 部分入库 2 已入库")
    private Integer entryStatus;

    @ApiModelProperty("付款状态: 0 未付款 1 部分付款 2 已付款")
    private Integer paymentStatus;

    @ApiModelProperty("冻结状态 false 未冻结，true 冻结")
    private Boolean orderFreezeStatus;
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
    /**
     * 创建人id
     */
    @ApiModelProperty("创建人id")
    private Long createBy;
    
    @ApiModelProperty("协作人名称")
    private String cooperationName;

    @ApiModelProperty("来源 0 新建 1 自动生成")
    private Integer source;

    @ApiModelProperty("费用金额")
    private BigDecimal totalCostAmount;
    
    @ApiModelProperty("标签")
    private List<BizLabelRelation> labels = new ArrayList<>();
}
