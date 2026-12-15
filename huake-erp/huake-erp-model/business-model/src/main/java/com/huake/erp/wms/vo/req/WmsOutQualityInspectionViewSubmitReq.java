package com.huake.erp.wms.vo.req;

import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;

/**
 * 出库检验单查看页面提交参数
 *
 * @author xiaokang
 * @since 2026-04-30
 */
@Getter
@Setter
public class WmsOutQualityInspectionViewSubmitReq implements Serializable {

    @ApiModelProperty(value = "主键id")
    private Long inspectionId;

    @ApiModelProperty(value = "流程实例ID")
    private Long instanceId;

}
