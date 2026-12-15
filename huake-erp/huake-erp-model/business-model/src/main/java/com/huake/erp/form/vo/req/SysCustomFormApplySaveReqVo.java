package com.huake.erp.form.vo.req;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;

import java.io.Serial;
import java.io.Serializable;
import java.util.Map;
/**
 * 自定义表单申请保存与提交请求参数
 *
 * @author 杨海生
 * @since 2026-03-12
 */

@Setter
@Getter
@ToString
@ApiModel(value = "SysCustomFormApplySaveReqVo", description = "我的申请保存入参")
public class SysCustomFormApplySaveReqVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty("申请单ID")
    private Long id;

    @ApiModelProperty("表单历史版本ID")
    private Long formId;

    @ApiModelProperty("表单数据")
    private Map<String, Object> formData;

    @ApiModelProperty("申请人ID")
    private Long preparedBy;

    @NotNull(message = "{NotNull.SysCustomFormApplySaveReqVo.deptId}")
    @ApiModelProperty(value = "申请人所属部门ID", required = true)
    private Long deptId;

    @NotBlank(message = "{NotBlank.SysCustomFormApplySaveReqVo.deptName}")
    @ApiModelProperty(value = "申请人所属部门名称", required = true)
    private String deptName;
}
