package com.huake.erp.form.vo.req;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;

/**
 * 自定义表单申请发起权限校验请求参数
 *
 * @author 杨海生
 * @since 2026-04-13
 */
@Setter
@Getter
@ToString
@ApiModel(value = "SysCustomFormApplyStartCheckReqVo", description = "新增复制申请发起前置校验入参")
public class SysCustomFormApplyStartCheckReqVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty("表单历史版本ID")
    private Long formId;
}
