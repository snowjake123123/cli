package com.huake.erp.wms.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * 手机端-单据产品仓库库位行（库位信息与库位下批次卡片，仓库信息上移产品卡）。
 *
 * @author 杨海生
 * @since 2026-08-29
 */
@Getter
@Setter
@ApiModel("手机端-单据产品仓库库位行")
public class WmsMobileInvInfoPositionRespVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 仓位 id
     */
    @ApiModelProperty(value = "仓位 id")
    private Long positionId;

    /**
     * 仓位编码
     */
    @ApiModelProperty(value = "仓位编码")
    private String positionCode;

    /**
     * 仓位名称
     */
    @ApiModelProperty(value = "仓位名称")
    private String positionName;

    /**
     * 该仓位下的批次卡片列表
     */
    @ApiModelProperty(value = "该仓位下的批次卡片列表")
    private List<WmsMobileInvInfoBatchRespVo> batches;
}
