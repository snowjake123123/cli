package com.huake.erp.wms.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * 手机端-单据产品仓库库位批次信息卡（仓库与产品 SKU 头信息同级，仓位与批次下沉）。
 *
 * @author 杨海生
 * @since 2026-08-29
 */
@Getter
@Setter
@ApiModel("手机端-单据产品仓库库位批次信息卡")
public class WmsMobileInvInfoRespVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 仓库 id
     */
    @ApiModelProperty(value = "仓库 id")
    private Long warehouseId;

    /**
     * 仓库名称，与产品信息同级返回，供前端组装顶部仓库页签
     */
    @ApiModelProperty(value = "仓库名称")
    private String warehouseName;

    /**
     * 仓库类型：1 标准仓库，2 赠品仓库，3 次品仓库，4 直发仓库
     */
    @ApiModelProperty(value = "仓库类型：1 标准仓库，2 赠品仓库，3 次品仓库，4 直发仓库")
    private Integer warehouseType;

    /**
     * 产品 id
     */
    @ApiModelProperty(value = "产品 id")
    private Long pdId;

    /**
     * 产品编码
     */
    @ApiModelProperty(value = "产品编码")
    private String pdCode;

    /**
     * 产品名称
     */
    @ApiModelProperty(value = "产品名称")
    private String pdCnName;

    /**
     * SKU 产品 id
     */
    @ApiModelProperty(value = "SKU 产品 id")
    private Long skuPdId;

    /**
     * SKU 编码
     */
    @ApiModelProperty(value = "SKU 编码")
    private String skuPdCode;

    /**
     * 产品规格，取产品主数据中文字符串规格
     */
    @ApiModelProperty(value = "产品规格")
    private String specsCnName;

    /**
     * 仓位列表，每个仓位下挂该 SKU 的批次卡片
     */
    @ApiModelProperty(value = "仓位列表，每个仓位下挂该 SKU 的批次卡片")
    private List<WmsMobileInvInfoPositionRespVo> positions;
}
