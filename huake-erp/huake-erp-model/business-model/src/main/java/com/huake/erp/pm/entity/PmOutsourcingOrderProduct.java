package com.huake.erp.pm.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.huake.erp.business.vo.req.pd.snapshot.BizCommonSkuSnapshotVo;
import com.huake.erp.common.entity.BizLabelRelation;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/**
 * 委外订单-产品信息表
 *
 * @author heyangyang
 * @since 2025-08-05
 */
@Getter
@Setter
@EqualsAndHashCode(callSuper = false)
@TableName("pm_outsourcing_order_product")
@ApiModel(value = "PmOutsourcingOrderProduct对象", description = "委外订单-产品信息表")
public class PmOutsourcingOrderProduct extends BizCommonSkuSnapshotVo implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
    * 主键id
    */
    @ApiModelProperty(value = "主键id")
    @TableId(value = "product_id", type = IdType.ASSIGN_ID)
    private Long productId;

    /**
    * spu快照ID
    */
    @ApiModelProperty(value = "spu快照ID")
    private Long spuSnapshotId;

    /**
    * sku快照ID
    */
    @ApiModelProperty(value = "sku快照ID")
    private Long skuSnapshotId;

    /**
    * 委外订单id
    */
    @ApiModelProperty(value = "委外订单id")
    private Long orderId;

    /**
    * BOM清单 id
    */
    @ApiModelProperty(value = "BOM清单 id")
    private Long bomId;

    /**
    * BOM编码
    */
    @ApiModelProperty(value = "BOM编码")
    private String bomCode;

    /**
    * BOM版本号
    */
    @ApiModelProperty(value = "BOM版本号")
    private String bomVersion;

    /**
    * 初始生产数量 后续填写的数量不能小于此数量
    */
    @ApiModelProperty(value = "销售数量 后续填写的数量不能小于此数量")
    private BigDecimal saleNum;

    /**
     * 待补充数量
     */
    @ApiModelProperty(value = "待补充数量 订单数量 - 销售数量(进可用库存的数量)")
    private BigDecimal replenishmentQuantity;

    /**
    * 生产数量
    */
    @ApiModelProperty(value = "生产数量")
    private BigDecimal productionNum;

    /**
    * 物料成本
    */
    @ApiModelProperty(value = "物料成本")
    private BigDecimal materialCost;

    /**
    * 费用成本
    */
    @ApiModelProperty(value = "费用成本")
    private BigDecimal cost;

    /**
    * 入库成本
    */
    @ApiModelProperty(value = "入库成本")
    private BigDecimal warehouseCost;

    /**
     * 入库数量
     */
    @ApiModelProperty(value = "入库数量")
    private BigDecimal receiptQuantity;

    /**
     * 备注
     */
    @ApiModelProperty(value = "备注")
    private String remark;
    
    @ApiModelProperty("标签")
    @TableField(exist = false)
    private List<BizLabelRelation> labels = new ArrayList<>();

}
