package com.huake.erp.business.vo.req.pd.snapshot;

import com.baomidou.mybatisplus.annotation.TableField;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;

/**
 * 产品SKU快照公用字段 VO
 *
 * @author xiaokang
 * @since 2025-04-23
 */
@Getter
@Setter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@ApiModel(value = "BizCommonSkuSnapshotVo 对象", description = "产品SKU快照公用字段 VO")
public class BizCommonSkuSnapshotVo extends BizCommonSpuSnapshotVo {

    @Serial
    private static final long serialVersionUID = 1L;

    @TableField("sku_snapshot_id")
    @ApiModelProperty("SKU快照ID")
    private Long skuSnapshotId;

    @TableField(exist = false)
    @ApiModelProperty(value = "SKU产品ID")
    private Long skuPdId;

    @TableField(exist = false)
    @ApiModelProperty(value = "SKU编码")
    private String skuPdCode;

    @ApiModelProperty(value = "供货商ID")
    @TableField(exist = false)
    private Long supplierId;

    @TableField(exist = false)
    @ApiModelProperty(value = "供货商编码")
    private String supplierCode;

    @TableField(exist = false)
    @ApiModelProperty(value = "供货商名称")
    private String supplierName;

    @TableField(exist = false)
    @ApiModelProperty(value = "供货商类型 0 :采购单位 1：生产单位 2:委外单位")
    private Integer supplierType;

    @TableField(exist = false)
    @ApiModelProperty(value = "供货等级")
    private Integer supplyGrade;

    @TableField(exist = false)
    @ApiModelProperty(value = "补充规格")
    private String replenishSpecs;

    @TableField(exist = false)
    @ApiModelProperty(name = "厂家货号")
    private String manufacturerNo;

    @TableField(exist = false)
    @ApiModelProperty(value = "生产周期")
    private String productionCycle;

    @TableField(exist = false)
    @ApiModelProperty(value = "备注")
    private String skuPdRemark;

    /**
     * 转换供货商类型为业务单类型
     *
     * @return 业务单类型
     */
    public Integer convertSupplierType() {
        if (supplierType == null) {
            return null;
        }
        if (supplierType == 0) {
            return BizSourceBillTypeEnum.PURCHASE_ORDER.getValue();
        }
        if (supplierType == 1) {
            return BizSourceBillTypeEnum.PRODUCTION_TASK_SHEET.getValue();
        }
        if (supplierType == 2) {
            return BizSourceBillTypeEnum.OUTSOURCING_ORDER.getValue();
        }
        return supplierType;
    }


}
