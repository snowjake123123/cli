package com.huake.erp.wms.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.huake.erp.business.vo.req.pd.snapshot.BizCommonSkuSnapshotVo;
import com.huake.erp.model.base.annotation.BigDecimalCustomize;
import com.huake.erp.wms.enums.WmsInspectionTypeEnum;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.constraints.Size;
import java.io.Serial;
import java.math.BigDecimal;

/**
 * 入库检验单产品表(WmsInQualityInspectionProduct)实体类
 *
 * @author sunxk
 * @since 2023-04-03
 */

@Getter
@Setter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@TableName(value = "wms_in_quality_inspection_product")
@ApiModel(value = "入库检验单产品表", description = "入库检验单产品表")
public class WmsInQualityInspectionProduct extends BizCommonSkuSnapshotVo {

    @Serial
    private static final long serialVersionUID = -23459597223896295L;


    @ApiModelProperty("入库检验单关联产品id")
    @TableId
    private Long id;

    @ApiModelProperty("入库检验单id")
    private Long inspectionId;
    /**
     * 源退货入库产品行ID；普通入库为空。
     */
    private Long sourceEntryProductId;

    @ApiModelProperty("检验结果0-未检验 1-部分合格 2-不合格 3-合格")
    private Integer inspectionResult;

    /**
     * @see WmsInspectionTypeEnum
     */
    @ApiModelProperty("入库检验方式  0 全检 1 抽检 2-免检")
    private Integer inWarehouseType;

    @ApiModelProperty("入库检验比例")
    @BigDecimalCustomize(scale = 2)
    private BigDecimal inWarehouseProportion;

    @ApiModelProperty("产品检验数量")
    private BigDecimal inspectionNum;

    @ApiModelProperty("产品到货数量")
    private BigDecimal inspectionArriveNum;

    @ApiModelProperty("合格数量")
    private BigDecimal qualifiedNum;

    @ApiModelProperty("不合格数量")
    private BigDecimal unqualifiedNum;

    @ApiModelProperty("合格率")
    @BigDecimalCustomize(scale = 2)
    private BigDecimal qualifiedRate;

    @ApiModelProperty("不合格原因")
    @Size(max = 20, message = "{Size.WmsInQualityInspectionProduct.unqualifiedReason}")
    private String unqualifiedReason;

    @ApiModelProperty("租户id")
    private Long tenantId;


}

