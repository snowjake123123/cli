package com.huake.erp.model.system.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.util.List;

/**
 * @author jiangzc
 * @since 2023-01-04
 */
@Getter
@Setter
@ToString
@ApiModel(value = "SysGeographicalAreaVo", description = "国家地区返参 对象")
public class SysGeographicalAreaTreeVo {

    private Long id;

    @ApiModelProperty(value = "英文名称")
    private String name;

    @ApiModelProperty(value = "中文名称")
    private String cname;

    private List<SysGeographicalAreaTreeVo> children;
}
