package com.huake.erp.pm.entity;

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

import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 委外订单-材料信息表
 *
 * @author heyangyang
 * @since 2025-08-05
 */
@Getter
@Setter
@EqualsAndHashCode(callSuper = false)
@TableName("pm_outsourcing_order_material")
@ApiModel(value = "PmOutsourcingOrderMaterial对象", description = "委外订单-材料信息表")
public class PmOutsourcingOrderMaterial extends BizCommonSkuSnapshotVo implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
    * 主键id
    */
    @ApiModelProperty(value = "主键id")
    @TableId(value = "material_id", type = IdType.ASSIGN_ID)
    private Long materialId;

    /**
    * 委外订单id
    */
    @ApiModelProperty(value = "委外订单id")
    private Long orderId;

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
    * 用量信息
    */
    @ApiModelProperty(value = "用量信息")
    @TableField("`usage`")
    private BigDecimal usage;

    /**
    * 建议材料数量
    */
    @ApiModelProperty(value = "建议材料数量")
    private BigDecimal suggestedMaterialQuantity;

    /**
    * 发料数量
    */
    @ApiModelProperty(value = "发料数量")
    private BigDecimal issueMaterialQuantity;

    /**
    * 已发料数量
    */
    @ApiModelProperty(value = "已发料数量")
    private BigDecimal receiveIssueMaterialQuantity;

    /**
    * 退料数量
    */
    @ApiModelProperty(value = "退料数量")
    private BigDecimal refundMaterialQuantity;


}
