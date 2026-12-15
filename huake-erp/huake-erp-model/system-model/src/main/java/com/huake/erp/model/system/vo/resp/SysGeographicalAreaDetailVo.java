package com.huake.erp.model.system.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

/**
 * @author jiangzc
 * @since 2023-01-11
 */
@Getter
@Setter
@ToString
@ApiModel(value = "SysGeographicalAreaDetailVo", description = "国家地区详情返参 对象")
public class SysGeographicalAreaDetailVo {

    @ApiModelProperty("id")
    private Long areaId;

    @ApiModelProperty("中文名称")
    private String cName;

    @ApiModelProperty("英文名称")
    private String name;

    @ApiModelProperty("所属区域id")
    private Long continentId;

    @ApiModelProperty("所属区域中文名称")
    private String continent;

    @ApiModelProperty("所属国家id")
    private Long countryId;

    @ApiModelProperty("所属国家中文名称")
    private String country;

    @ApiModelProperty("所属分类id")
    private Long stateId;

    @ApiModelProperty("所属分类中文名称")
    private String state;

    @ApiModelProperty("时区id")
    private String timeZone;

    @ApiModelProperty("时区展示")
    private String timeZoneName;
}
