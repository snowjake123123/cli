package com.huake.erp.model.system.vo.req;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.util.List;

/**
 * 字段权限保存入参
 *
 * @author wangkai
 * @since 2023-06-29
 */
@Getter
@Setter
@ToString
@ApiModel(value = "sysRoleFieldVo", description = "字段权限保存入参")
public class SysRoleFieldVo {

    @ApiModelProperty(value = "方案ID")
    private Long schemeId;

    @ApiModelProperty(value = "字段ID列表-显示隐藏")
    private List<Long> fieldIdList;

    @ApiModelProperty(value = "字段ID列表-可编辑")
    private List<Long> editFieldIdList;
}
