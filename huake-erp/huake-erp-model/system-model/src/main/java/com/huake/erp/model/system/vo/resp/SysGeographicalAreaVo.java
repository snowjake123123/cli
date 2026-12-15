package com.huake.erp.model.system.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

/**
 * @author jiangzc
 * @since 2023-01-04
 */
@Getter
@Setter
@ToString
@ApiModel(value = "SysGeographicalAreaVo", description = "国家地区返参 对象")
public class SysGeographicalAreaVo {

    @ApiModelProperty("id")
    private Long areaId;

    @ApiModelProperty("中文名称")
    private String cName;

    @ApiModelProperty("英文名称")
    private String name;

    @ApiModelProperty("时区")
    private String timeZone;

    @ApiModelProperty("分类")
    private String state;

    @ApiModelProperty("分类id")
    private Long stateId;

    @ApiModelProperty("国家")
    private String country;
}
