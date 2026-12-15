package com.huake.erp.pm.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.huake.erp.business.vo.req.pd.snapshot.BizCommonSkuSnapshotVo;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.constraints.NotNull;
import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 委外发料单-物料信息
 *
 * @author heyangyang
 * @since 2025-08-20
 */
@Getter
@Setter
@EqualsAndHashCode(callSuper = false)
@ToString(callSuper = true)
@TableName("pm_outsourcing_issue_material")
@ApiModel(value = "PmOutsourcingIssueMaterial对象", description = "委外发料单-物料信息")
public class PmOutsourcingIssueMaterial extends BizCommonSkuSnapshotVo implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 主键id
     */
    @ApiModelProperty(value = "主键id")
    @TableId(value = "material_id", type = IdType.ASSIGN_ID)
    private Long materialId;

    /**
     * 委外发料单主键id
     */
    @ApiModelProperty(value = "委外发料单主键id")
    private Long issueId;

    /**
     * 委外订单物料单id
     */
    @ApiModelProperty(value = "委外订单物料单id")
    private Long outsourcingMaterialId;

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
    @NotNull(message = "{NotNull.PmOutsourcingIssueMaterial.bomId}")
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
     * 订单数量
     */
    private BigDecimal orderQuantity;

    /**
     * 发料数量
     */
    @ApiModelProperty(value = "发料数量")
    private BigDecimal issueMaterialQuantity;

    /**
     * 剩余发料数量
     */
    @ApiModelProperty(value = "剩余发料数量")
    private BigDecimal residueIssueMaterialQuantity;

    /**
     * 已发料数量
     */
    @ApiModelProperty(value = "已发料数量")
    private BigDecimal ceaseIssueMaterialQuantity;


}
