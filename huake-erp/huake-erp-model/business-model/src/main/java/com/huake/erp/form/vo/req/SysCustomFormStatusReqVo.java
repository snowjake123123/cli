package com.huake.erp.form.vo.req;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
/**
 * 自定义表单状态启用与禁用请求参数
 *
 * @author 杨海生
 * @since 2026-03-12
 */

@Setter
@Getter
@ToString
@ApiModel(value = "SysCustomFormStatusReqVo", description = "表单启用禁用入参")
public class SysCustomFormStatusReqVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty("表单ID")
    private Long id;

    @ApiModelProperty("表单状态 0-未启用 1-已启用")
    private Integer formStatus;
}
