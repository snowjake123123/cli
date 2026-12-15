package com.huake.erp.hr.vo.resp.scheme;

import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;

/**
 * 详情页按钮权限校验
 *
 * @author heyangyang
 * @since 2024-12-28
 */
@Getter
@Setter
public class PerfEvaluationBtnPermissionVo implements Serializable {

    @ApiModelProperty(value = "是否可以申诉")
    private Boolean canAppeal = false;

}
