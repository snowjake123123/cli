package com.huake.erp.wms.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.huake.erp.business.vo.req.pd.snapshot.BizCommonSpuSnapshotVo;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serial;
import java.util.List;

/**
 * 出库检验单产品表
 *
 * @author heyangyang
 * @since 2023-04-26
 */
@Data
@EqualsAndHashCode(callSuper = false)
@TableName("wms_out_quality_inspection_product")
@ApiModel(value = "WmsOutQualityInspectionProduct对象", description = "出库检验单产品表")
public class WmsOutQualityInspectionProduct extends BizCommonSpuSnapshotVo {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 主键id
     */
    @ApiModelProperty(value = "主键id")
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    /**
     * 出库检验单id
     */
    @ApiModelProperty(value = "出库检验单id")
    @TableField("inspection_id")
    private Long inspectionId;

    @ApiModelProperty("spu快照id")
    @TableField("spu_snapshot_id")
    private Long spuSnapshotId;

    /**
     * 检验结果0-未检验 1-部分合格 2-不合格 3-合格
     */
    @ApiModelProperty(value = "检验结果0-未检验 1-部分合格 2-不合格 3-合格")
    @TableField("inspection_result")
    private Integer inspectionResult;

    /**
     * 出库检验方式  0 全检 1 抽检 2-免检
     */
    @ApiModelProperty(value = "出库检验方式  0 全检 1 抽检 2-免检")
    @TableField("out_warehouse_type")
    private Integer outWarehouseType;

    /**
     * 源单id
     */
    @ApiModelProperty(value = "源单id")
    @TableField("source_bill_id")
    private Long sourceBillId;

    /**
     * 源单编号
     */
    @ApiModelProperty(value = "源单编号")
    @TableField("source_bill_code")
    private String sourceBillCode;

    /**
     * 拣配包装单和产品的关联id
     */
    @ApiModelProperty(value = "拣配包装单和产品的关联id")
    @TableField("packing_product_id")
    private Long packingProductId;

    /**
     * 租户id
     */
    @ApiModelProperty(value = "租户id")
    @TableField("tenant_id")
    private Long tenantId;

    @ApiModelProperty(value = "sku列表")
    @TableField(exist = false)
    private List<WmsOutQualityInspectionProductSku> skuList;

}
