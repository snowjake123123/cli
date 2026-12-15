package com.huake.erp.pm.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;
import java.math.BigDecimal;

/**
 * @author jiangzc
 * @since 2025-08-21
 */
@Getter
@Setter
@TableName("pm_outsourcing_packing_material")
@ApiModel(value = "PmOutsourcingPackingMaterial", description = "委外拣配单-产品信息")
public class PmOutsourcingPackingMaterial implements Serializable {

    /**
     * 主键id
     */
    @ApiModelProperty(value = "主键id")
    @TableId(value = "material_id", type = IdType.ASSIGN_ID)
    private Long materialId;

    @ApiModelProperty(value = "外拣配单ID")
    private Long packingId;

    @ApiModelProperty(value = "spu快照ID")
    private Long spuSnapshotId;

    @ApiModelProperty(value = "sku快照ID")
    private Long skuSnapshotId;

    @ApiModelProperty(value = "供货商ID")
    private Long supplierId;

    @ApiModelProperty(value = "供货商编码")
    private String supplierCode;

    @ApiModelProperty(value = "供货商名称")
    private String supplierName;

    @ApiModelProperty(value = "委外订单id")
    private Long orderId;

    @ApiModelProperty("订单数量")
    private BigDecimal orderNum;

    @ApiModelProperty("计量单位")
    private String meterUnitName;

    @ApiModelProperty("发货数量")
    private BigDecimal sendNum;

    @ApiModelProperty("合格数量")
    private BigDecimal qualifiedNum;

    @ApiModelProperty("包装数量")
    private BigDecimal packingNum;

    @ApiModelProperty("打包状态 0 未打包、1 部分打包、2 已打包")
    private Integer packingStatus;

    @ApiModelProperty("出库检验方式  0 全检 1 抽检 2-免检")
    private Integer outWarehouseType;

    @ApiModelProperty("抽检比例")
    private BigDecimal proportion;

    @ApiModelProperty("租户号")
    private Long tenantId;
}
