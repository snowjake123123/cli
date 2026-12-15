package com.huake.erp.business.vo.resp.trace;


import com.fasterxml.jackson.annotation.JsonFormat;
import com.huake.erp.common.entity.BizLabelRelation;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

/**
 * 销售订单入库跟踪vo
 *
 * @author xiaokang
 * @since 2025-03-05
 */
@Setter
@Getter
@ToString
@ApiModel(value = "BizProductEntryTraceVo", description = "销售订单入库跟踪vo")
public class BizProductEntryTraceVo implements Serializable {
    @Serial
    private static final long serialVersionUID = -68554760349208693L;
    /**
     * 产品 ID。
     */
    @ApiModelProperty("产品id")
    private Long pdId;

    /**
     * SKU ID。
     */
    @ApiModelProperty("skuPdId")
    private Long skuPdId;

    /**
     * 产品编码
     */
    @ApiModelProperty("产品编码")
    private String pdCode;

    /**
     * 产品 SKU 编码。
     */
    @ApiModelProperty("产品sku编码")
    private String skuPdCode;

    /**
     * 产品中文名称。
     */
    @ApiModelProperty("产品中文名称")
    private String pdCnName;

    /**
     * 产品中文型号。
     */
    @ApiModelProperty("产品中文型号")
    private String pdCnModel;

    /**
     * 产品中文规格。
     */
    @ApiModelProperty("产品中文规格")
    private String specsCnName;
    /**
     * 产品名称英文
     */
    @ApiModelProperty("产品英文名称")
    private String pdEnName;
    /**
     * 产品型号英文
     */
    @ApiModelProperty("产品英文型号")
    private String pdEnModel;
    /**
     * 产品规格英文
     */
    @ApiModelProperty("产品英文规格")
    private String specsEnName;
    /**
     * 计量单位
     */
    @ApiModelProperty("计量单位")
    private String meterUnitName;
    /**
     * 计量单位英文名称
     */
    @ApiModelProperty(value = "计量单位英文名称")
    private String meterUnitEnName;

    /**
     * 下游采购订单、生产任务单或委外订单 ID；未生成单据时为空。
     */
    @ApiModelProperty("下游备货单据id")
    private Long orderId;
    /**
     * 订单数量
     */
    @ApiModelProperty("订单数量")
    private BigDecimal orderNum;
    /**
     * 待采购数量/生产数量
     */
    @ApiModelProperty("待采购数量/生产数量")
    private BigDecimal replenishmentQuantity;
    /**
     * 备货方式
     */
    @ApiModelProperty("备货方式")
    private Integer stockUp;

    /**
     * 下游单据类型：采购订单 3、生产订单 7、委外订单 112。
     */
    @ApiModelProperty("下游单据类型，采购订单/生产订单/委外订单")
    private Integer billType;
    /**
     * 使用库存数量
     */
    @ApiModelProperty(value = "使用库存数量")
    private BigDecimal lockQuantity;
    /**
     * 供货计划单id
     */
    @ApiModelProperty("供货计划单id")
    private Long supplyPlanId;

    /**
     * 拆单后的供货计划 ID 集合，逗号分隔，仅用于汇总下游查询。
     */
    @ApiModelProperty("供货计划单id集合，逗号分隔")
    private String supplyPlanIds;

    /**
     * 对应 SKU 的入库记录及各自的下游备货单据字段，作废单保留其状态。
     */
    @ApiModelProperty("SKU 对应的入库单及备货单据记录")
    private List<BizStockingEntryTraceVo> entryTraces = new ArrayList<>();

    /**
     * 下游备货单据编号。
     */
    @ApiModelProperty("下游备货单据编号")
    private String orderCode;

    /**
     * 下游单据状态，具体枚举由 billType 对应的单据类型决定。
     */
    @ApiModelProperty("下游备货单据状态，按billType解释")
    private Integer orderStatus;

    /**
     * 下游备货单据日期，格式 yyyy-MM-dd，时区 GMT+8。
     */
    @ApiModelProperty("下游备货单据日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date orderDate;

    /**
     * 下游备货单据制单人姓名。
     */
    @ApiModelProperty("下游备货单据制单人姓名")
    private String createName;

    /**
     * 采购数量，单位为产品计量单位。
     */
    @ApiModelProperty("采购数量")
    private BigDecimal purchaseNum;

    /**
     * 生产或委外数量，单位为产品计量单位。
     */
    @ApiModelProperty("生产或委外数量")
    private BigDecimal productionNum;

    /**
     * 采购交货周期，单位为天。
     */
    @ApiModelProperty("采购交货周期(天)")
    private Integer deliveryCycle;

    /**
     * 生产或委外预计交货日期，格式 yyyy-MM-dd，时区 GMT+8。
     */
    @ApiModelProperty("预计交货日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date estimatedDeliveryDate;

    /**
     * 下游备货单据标签。
     */
    @ApiModelProperty("下游备货单据标签")
    private List<BizLabelRelation> labels = new ArrayList<>();

    /**
     * 获取产品与 SKU 的组合键。
     *
     * @return 产品 ID 与 SKU ID 组合键
     */
    public String getPdKey() {
        return this.pdId + "_" + this.skuPdId;
    }

}

