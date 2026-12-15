package com.huake.erp.form.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;

/**
 * 自定义表单设计配置返回对象
 *
 * @author 杨海生
 * @since 2026-03-12
 */
@Setter
@Getter
@ToString
@ApiModel(value = "FormDesignSettingRespVo", description = "表单设计")
public class DesignSetting implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty("rules JSON")
    private String rulesJson;

    @ApiModelProperty("options JSON")
    private String optionsJson;
}