package com.huake.erp.model.system.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * 字段模块
 *
 * @author wangkai
 * @since 2023-06-29
 */
@Getter
@Setter
@ToString
@ApiModel(value = "sysFieldSchemeModuleVo", description = "字段模块")
public class SysFieldSchemeModuleVo implements Serializable {

    @Serial
    private static final long serialVersionUID = -3673908834024729088L;

    @ApiModelProperty(value = "模块ID")
    private String mdlId;

    @ApiModelProperty(value = "模块代码")
    private String mdlCode;

    @ApiModelProperty(value = "模块名称")
    private String mdlName;

    @ApiModelProperty(value = "是否封装对象 true-是 false-否 ，false表示该模块的字段在根节点下，没有封装进vo")
    private Boolean isPackage;

    @ApiModelProperty(value = "字段集合")
    private List<SysFieldSimpleVo> fieldList;
}
