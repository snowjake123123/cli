package com.huake.erp.business.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.huake.erp.business.vo.req.pd.snapshot.BizCommonSkuSnapshotVo;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;

import javax.validation.constraints.NotNull;
import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 生产任务单-材料信息表
 *
 * @author heyangyang
 * @since 2025-07-15
 */
@Getter
@Setter
@EqualsAndHashCode(callSuper = false)
@TableName("biz_production_material")
@ApiModel(value = "BizProductionMaterial对象", description = "生产任务单-材料信息表")
public class BizProductionMaterial extends BizCommonSkuSnapshotVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 主键id
     */
    @ApiModelProperty(value = "主键id")
    @TableId(value = "material_id", type = IdType.ASSIGN_ID)
    private Long materialId;

    /**
     * 生产任务单id
     */
    @ApiModelProperty(value = "生产任务单id")
    @TableField("order_id")
    private Long orderId;

    /**
     * spu快照ID
     */
    @ApiModelProperty(value = "spu快照ID")
    @TableField("spu_snapshot_id")
    private Long spuSnapshotId;

    /**
     * sku快照ID
     */
    @ApiModelProperty(value = "sku快照ID")
    @TableField("sku_snapshot_id")
    private Long skuSnapshotId;

    /**
     * BOM清单 id
     */
    @ApiModelProperty(value = "BOM清单 id")
    @NotNull(message = "{NotNull.BizProductionMaterial.bomId}")
    @TableField("bom_id")
    private Long bomId;

    /**
     * BOM编码
     */
    @ApiModelProperty(value = "BOM编码")
    @TableField("bom_code")
    private String bomCode;

    /**
     * BOM版本号
     */
    @ApiModelProperty(value = "BOM版本号")
    @TableField("bom_version")
    private String bomVersion;

    /**
     * 用量信息
     */
    @ApiModelProperty(value = "用量信息")
    @TableField("`usage`")
    private BigDecimal usage;

    /**
     * 建议材料数量
     */
    @ApiModelProperty(value = "建议材料数量")
    @TableField("suggested_material_quantity")
    private BigDecimal suggestedMaterialQuantity;

    /**
     * 领料数量
     */
    @ApiModelProperty(value = "领料数量")
    @TableField("material_quantity")
    private BigDecimal materialQuantity;

    /**
     * 已领料数量
     */
    @ApiModelProperty(value = "已领料数量")
    @TableField("receive_material_quantity")
    private BigDecimal receiveMaterialQuantity;

    /**
     * 退料数量
     */
    @ApiModelProperty(value = "退料数量")
    @TableField("refund_material_quantity")
    private BigDecimal refundMaterialQuantity;


}
