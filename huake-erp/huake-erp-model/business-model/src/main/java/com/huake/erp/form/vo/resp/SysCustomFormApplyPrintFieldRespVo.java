package com.huake.erp.form.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;

/**
 * 自定义表单申请单打印字段视图对象
 *
 * @author 杨海生
 * @since 2026-08-16
 */
@Getter
@Setter
@ToString
@ApiModel(value = "SysCustomFormApplyPrintFieldRespVo", description = "自定义表单申请单打印字段")
public class SysCustomFormApplyPrintFieldRespVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty("字段名称（历史字段名称）")
    private String fieldName;

    @ApiModelProperty("字段值（格式化后的展示值，空字段为空字符串）")
    private String fieldValue;
}
