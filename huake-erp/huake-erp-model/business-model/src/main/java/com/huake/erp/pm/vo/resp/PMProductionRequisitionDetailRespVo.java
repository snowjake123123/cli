package com.huake.erp.pm.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serializable;
import java.util.List;

/**
 * 生产领料单详情页
 *
 * @author heyangyang
 * @since 2025-07-21
 */

@Getter
@Setter
@ToString(callSuper = true)
@ApiModel(value = "PMProductionRequisitionDetailRespVo", description = "生产领料单-详情数据")
public class PMProductionRequisitionDetailRespVo implements Serializable {

    @ApiModelProperty("生产领料单基础信息")
    private PMProductionRequisitionRespVo requisition;

    @ApiModelProperty("生产领料单明细")
    private List<PmProductionRequisitionMaterialRespVo> materialList;

}
