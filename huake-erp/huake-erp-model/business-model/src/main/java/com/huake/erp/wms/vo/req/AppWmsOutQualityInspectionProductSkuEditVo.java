package com.huake.erp.wms.vo.req;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import javax.validation.constraints.NotNull;
import java.math.BigDecimal;

/**
 * 手机端-出库检验单产品SKU编辑数据
 *
 * @author jiangzc
 * @since 2026-04-29
 */
@Getter
@Setter
@ApiModel(value = "AppWmsOutQualityInspectionProductSkuEditVo", description = "手机端-出库检验单产品SKU编辑数据")
public class AppWmsOutQualityInspectionProductSkuEditVo {

    /**
     * 检验单产品SKU主键id
     */
    @ApiModelProperty(value = "检验单产品SKU主键id")
    @NotNull(message = "{NotNull.AppWmsOutQualityInspectionProductSkuEditVo.id}")
    private Long id;

    /**
     * 产品SKU编码
     */
    @ApiModelProperty("产品SKU编码")
    private String skuPdCode;

    /**
     * 产品规格
     */
    @ApiModelProperty("产品规格")
    private String specsCnName;

    /**
     * 系统批次号，送检时按分配明细自动带出的只读快照，编辑提交不落库
     */
    @ApiModelProperty("系统批次号")
    private String systemBatchNo;

    /**
     * 批次来源：1 采购 2 生产 3 委外 4 其他 5 期初 6 退货
     */
    @ApiModelProperty("批次来源：1 采购 2 生产 3 委外 4 其他 5 期初 6 退货")
    private Integer systemBatchType;

    /**
     * 外部批次号，送检时按分配明细自动带出的只读快照，编辑提交不落库
     */
    @ApiModelProperty("外部批次号")
    private String externalBatchNo;

    /**
     * 检查数量
     */
    @ApiModelProperty(value = "检查数量")
    private BigDecimal inspectionNum;

    /**
     * 合格数量
     */
    @ApiModelProperty(value = "合格数量")
    private BigDecimal qualifiedNum;

    /**
     * 不合格数量
     */
    @ApiModelProperty(value = "不合格数量")
    private BigDecimal unqualifiedNum;

    /**
     * 合格率
     */
    @ApiModelProperty(value = "合格率")
    private BigDecimal qualifiedRate;

    /**
     * 检验结果0-未检验 1-部分合格 2-不合格 3-合格
     */
    @ApiModelProperty(value = "检验结果0-未检验 1-部分合格 2-不合格 3-合格", hidden = true)
    private Integer inspectionResult;

    /**
     * 不合格原因
     */
    @ApiModelProperty(value = "不合格原因")
    private String unqualifiedReason;

}
