package com.huake.erp.wms.vo.resp.quality;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;

/**
 * 制单人以及源制单人返回数据
 *
 * @author heyangyang
 * @since 2023-04-26
 */
@Getter
@Setter
@ApiModel(value = "WmsOutQualityInspectionCreatorVo", description = "制单人以及源制单人返回数据")
public class WmsOutQualityInspectionCreatorVo implements Serializable {

    /**
     * 制单人id/源制单人id
     */
    @ApiModelProperty(value = "制单人id/源制单人id")
    private Long userId;

    /**
     * 制单人名称/源制单人名称
     */
    @ApiModelProperty(value = "制单人名称/源制单人名称")
    private String userName;

}
