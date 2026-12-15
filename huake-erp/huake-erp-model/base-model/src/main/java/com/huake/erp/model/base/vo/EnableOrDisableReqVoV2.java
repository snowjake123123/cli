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
 * @author wangkai
 * @since 2023-03-03
 */
@Getter
@Setter
@ToString
@ApiModel(value = "EnableOrDisableReqVo", description = "启用停用公用VO对象")
public class EnableOrDisableReqVoV2 {

    @NotEmpty(message = "{NotEmpty.EnableOrDisableReqVoV2.idList}")
    @ApiModelProperty("操作id")
    private List<Long> idList;

    @NotNull(message = "{NotNull.EnableOrDisableReqVoV2.status}")
    @ApiModelProperty("状态 true-启用 false-停用")
    private Boolean status;

}
