package com.huake.erp.wms.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.util.List;

/**
 * 手机端-库存余额仓库明细行。
 *
 * @author 杨海生
 * @since 2026-08-28
 */
@Getter
@Setter
@ApiModel("手机端-库存余额仓库明细行")
public class WmsMobileInvWarehouseRespVo {

    /**
     * SKU产品id
     */
    @ApiModelProperty(value = "SKU产品id")
    private Long skuPdId;

    /**
     * 仓库id
     */
    @ApiModelProperty(value = "仓库id")
    private Long whsId;

    /**
     * 仓库名称
     */
    @ApiModelProperty(value = "仓库名称")
    private String whsName;

    /**
     * 仓库类型：1 标准仓库，2 赠品仓库，3 次品仓库，4 直发仓库
     */
    @ApiModelProperty(value = "仓库类型：1 标准仓库，2 赠品仓库，3 次品仓库，4 直发仓库")
    private Integer whsType;

    /**
     * 仓库类型名称
     */
    @ApiModelProperty(value = "仓库类型名称")
    private String whsTypeName;

    /**
     * 库存数量
     */
    @ApiModelProperty(value = "库存数量")
    private BigDecimal invCount;

    /**
     * 可用数量
     */
    @ApiModelProperty(value = "可用数量")
    private BigDecimal avlCount;

    /**
     * 冻结数量，含未分配占用、已分配、已拣待出
     */
    @ApiModelProperty(value = "冻结数量，含未分配占用、已分配、已拣待出")
    private BigDecimal frzCount;

    /**
     * 中文规格
     */
    @ApiModelProperty(value = "中文规格")
    private String specsCnName;

    /**
     * 该仓库内本 SKU 的批次卡片列表，与批次信息页卡片同构
     */
    @ApiModelProperty(value = "该仓库内本 SKU 的批次卡片列表")
    private List<WmsMobileInvBatchRespVo> batches;
}
