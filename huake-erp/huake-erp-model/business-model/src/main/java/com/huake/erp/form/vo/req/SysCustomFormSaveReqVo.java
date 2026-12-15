package com.huake.erp.form.vo.req;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;

/**
 * 自定义表单设计规则与属性保存参数
 *
 * @author 杨海生
 * @since 2026-03-12
 */
@Setter
@Getter
@ToString
@ApiModel(value = "SysCustomFormSaveReqVo", description = "表单保存入参")
public class SysCustomFormSaveReqVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty("表单ID")
    private Long id;

    @ApiModelProperty("表单分类ID")
    private Long catalogId;

    @ApiModelProperty("是否保存并启用")
    private Boolean enable;

    @ApiModelProperty("基础设置")
    private BasicSetting basicSetting;

    @ApiModelProperty("表单设计")
    private DesignSetting designSetting;

    @ApiModelProperty("审批设置")
    private ApprovalSetting approvalSetting;
}
