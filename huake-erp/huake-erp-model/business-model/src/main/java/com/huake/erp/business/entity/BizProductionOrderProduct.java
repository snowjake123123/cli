package com.huake.erp.business.entity;


import com.baomidou.mybatisplus.annotation.FieldStrategy;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import com.huake.erp.business.vo.req.pd.snapshot.BizCommonSkuSnapshotVo;
import com.huake.erp.common.entity.BizLabelRelation;
import com.huake.erp.print.annotation.NoFormatBigDecimal;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/**
 * 生产任务单-产品信息表(BizProductionOrderProduct)实体类
 *
 * @author jiangzc
 * @since 2023-06-12
 */
@Setter
@Getter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = false)
@TableName(value = "biz_production_order_product")
@ApiModel(value = "BizProductionOrderProduct", description = "生产任务单-产品信息表-实体类")
public class BizProductionOrderProduct extends BizCommonSkuSnapshotVo {
    @Serial
    private static final long serialVersionUID = 310917632299402377L;
    /**
     * 主键id
     */
    @ApiModelProperty("主键id")
    private Long id;
    /**
     * 生产任务单id
     */
    @ApiModelProperty("生产任务单id")
    private Long orderId;

    @ApiModelProperty("BOM表id")
    private Long bomId;

    @ApiModelProperty("BOM编码")
    private String bomCode;

    @ApiModelProperty("BOM版本号")
    private String bomVersion;

    /**
     * 生产数量
     */
    @ApiModelProperty("生产数量")
    @NoFormatBigDecimal
    private BigDecimal productionNum;

    @ApiModelProperty("销售数量")
    @NoFormatBigDecimal
    private BigDecimal saleNum;

    @ApiModelProperty("补充数量")
    @NoFormatBigDecimal
    private BigDecimal replenishmentQuantity;

    /**
     * 实际数量
     */
    @ApiModelProperty("实际数量，超量入库部分不触发回填")
    @NoFormatBigDecimal
    private BigDecimal actualNum;
    /**
     * 成本单价
     */
    @ApiModelProperty("成本单价(bom新版本无用)")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private BigDecimal unitPrice;
    /**
     * 成本金额
     */
    @ApiModelProperty("成本金额(bom新版本无用)")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private BigDecimal orderAmount;

    @ApiModelProperty("物料成本")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private BigDecimal materialCost;

    @ApiModelProperty("费用成本")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private BigDecimal cost;

    @ApiModelProperty("入库成本")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private BigDecimal warehouseCost;

    /**
     * 本位币金额
     */
    @ApiModelProperty(value = "本位币金额")
    private BigDecimal baseCurrencyProductAmount;
    /**
     * 生产周期（天）
     */
    @ApiModelProperty("生产周期（天）")
    private String productionCycle;
    /**
     * 备注
     */
    @ApiModelProperty("备注")
    private String remark;
    /**
     * 0 新增， 1 生成
     */
    @ApiModelProperty("0 新增， 1 生成")
    private Integer source;
    /**
     * 租户id
     */
    @ApiModelProperty("租户id")
    private Long tenantId;
    
    @ApiModelProperty("标签")
    @TableField(exist = false)
    private List<BizLabelRelation> labels = new ArrayList<>();

}
