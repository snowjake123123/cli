package com.huake.erp.wms.vo.resp.quality;

import com.huake.erp.wms.entity.WmsOutQualityInspection;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;
import java.util.List;

/**
 * 出库检验单分页数据返回
 *
 * @author heyangyang
 * @since 2023-04-27
 */
@Getter
@Setter
@EqualsAndHashCode(callSuper = true)
@ApiModel(value = "WmsOutQualityInspectionPageRespVo", description = "出库检验单分页数据返回")
public class WmsOutQualityInspectionPageRespVo extends WmsOutQualityInspection implements Serializable {

    /**
     * 源制单人名称列表
     */
    @ApiModelProperty(value = "源制单人名称列表")
    private List<String> sourceBillUserNames;

    /**
     * 源单单号
     */
    @ApiModelProperty(value = "源单单号")
    private List<String> sourceBillCodes;
}
