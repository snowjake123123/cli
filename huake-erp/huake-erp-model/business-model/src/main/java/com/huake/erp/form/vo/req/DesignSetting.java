package com.huake.erp.form.vo.req;

import com.alibaba.fastjson2.JSON;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;

/**
 * 自定义表单设计配置请求对象
 *
 * @author 杨海生
 * @since 2026-03-12
 */
@Setter
@ToString
@ApiModel(value = "FormDesignSettingReqVo", description = "表单设计")
public class DesignSetting implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty("rules JSON")
    private Object rulesJson;

    @ApiModelProperty("options JSON")
    private Object optionsJson;

    public String getRulesJson() {
        return toJsonString(rulesJson);
    }

    public String getOptionsJson() {
        return toJsonString(optionsJson);
    }

    private String toJsonString(Object value) {
        if (value == null) {
            return null;
        }
        if (value instanceof String str) {
            return str;
        }
        return JSON.toJSONString(value);
    }
}
