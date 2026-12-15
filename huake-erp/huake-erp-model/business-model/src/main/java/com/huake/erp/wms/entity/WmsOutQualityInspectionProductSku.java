package com.huake.erp.wms.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.huake.erp.business.vo.req.pd.snapshot.BizCommonSkuSnapshotVo;
import com.huake.erp.model.base.annotation.BigDecimalCustomize;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serial;
import java.math.BigDecimal;

/**
 * 出库检验单sku信息
 *
 * <p>批次化后同一 SKU 的不同 仓库+仓位+批次 拆为多行，批次字段由送检时的 WMS 分配明细
 * 自动带出并只读；每行分别记录检验结果，不得按 SKU 合并。</p>
 *
 * @author xiaokang
 * @since 2026-04-29
 */
@Data
@EqualsAndHashCode
@TableName("wms_out_quality_inspection_product_sku")
@ApiModel(value = "WmsOutQualityInspectionProduct对象", description = "出库检验单产品表")
public class WmsOutQualityInspectionProductSku extends BizCommonSkuSnapshotVo {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 主键id
     */
    @ApiModelProperty(value = "主键id")
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    @ApiModelProperty(value = "检验产品主键id")
    @TableField("inspection_product_id")
    private Long inspectionProductId;

    @ApiModelProperty("sku快照id")
    @TableField("sku_snapshot_id")
    private Long skuSnapshotId;

    @ApiModelProperty("spu快照ID")
    @TableField(value = "spu_snapshot_id", exist = false)
    private Long spuSnapshotId;

    /**
     * 系统批次号（送检时分配快照，只读）
     */
    @ApiModelProperty(value = "系统批次号")
    @TableField("system_batch_no")
    private String systemBatchNo;

    /**
     * 批次来源类型: 1 采购 2 生产 3 委外 4 其他 5 期初 6 退货
     */
    @ApiModelProperty(value = "批次来源类型: 1 采购 2 生产 3 委外 4 其他 5 期初 6 退货")
    @TableField("system_batch_type")
    private Integer systemBatchType;

    /**
     * 外部批次号（送检时分配快照，只读）
     */
    @ApiModelProperty(value = "外部批次号")
    @TableField("external_batch_no")
    private String externalBatchNo;

    /**
     * 检验结果0-未检验 1-部分合格 2-不合格 3-合格
     */
    @ApiModelProperty(value = "检验结果0-未检验 1-部分合格 2-不合格 3-合格")
    @TableField("inspection_result")
    private Integer inspectionResult;

    /**
     * 出运数量
     */
    @ApiModelProperty(value = "出运数量")
    @TableField("order_num")
    private BigDecimal orderNum;

    /**
     * 送检数量
     */
    @ApiModelProperty(value = "送检数量")
    @TableField("shipment_quantity_num")
    private BigDecimal shipmentQuantityNum;

    /**
     * 抽检比例
     */
    @ApiModelProperty(value = "抽检比例")
    @TableField("proportion")
    @BigDecimalCustomize(scale = 2)
    private BigDecimal proportion;

    /**
     * 检查数量
     */
    @ApiModelProperty(value = "送检数量")
    @TableField("inspection_num")
    private BigDecimal inspectionNum;

    /**
     * 合格数量
     */
    @ApiModelProperty(value = "合格数量")
    @TableField("qualified_num")
    private BigDecimal qualifiedNum;

    /**
     * 不合格数量
     */
    @ApiModelProperty(value = "不合格数量")
    @TableField("unqualified_num")
    private BigDecimal unqualifiedNum;

    /**
     * 合格率
     */
    @ApiModelProperty(value = "合格率")
    @TableField("qualified_rate")
    @BigDecimalCustomize(scale = 2)
    private BigDecimal qualifiedRate;

    /**
     * 不合格原因
     */
    @ApiModelProperty(value = "不合格原因")
    @TableField("unqualified_reason")
    private String unqualifiedReason;

    /**
     * 租户id
     */
    @ApiModelProperty(value = "租户id")
    @TableField("tenant_id")
    private Long tenantId;


}
