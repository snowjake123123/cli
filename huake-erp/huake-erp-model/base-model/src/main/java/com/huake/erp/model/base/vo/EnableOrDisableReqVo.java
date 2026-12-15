package com.huake.erp.model.base.vo;


import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.constraints.NotEmpty;
import javax.validation.constraints.NotNull;
import java.util.List;

/**
 * @author xiaokang
 * @since 2022-12-22
 */
@Getter
@Setter
@ToString
@ApiModel(value = "EnableOrDisableReqVo", description = "启用停用公用VO对象")
public class EnableOrDisableReqVo {

    @NotEmpty(message = "{NotEmpty.EnableOrDisableReqVo.idList}")
    @ApiModelProperty("操作id")
    private List<Long> idList;

    @NotNull(message = "{NotNull.EnableOrDisableReqVo.status}")
    @ApiModelProperty("状态 0-启用 1-停用")
    private Integer status;

}
