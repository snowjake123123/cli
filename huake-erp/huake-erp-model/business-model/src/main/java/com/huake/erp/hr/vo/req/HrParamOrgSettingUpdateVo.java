package com.huake.erp.hr.vo.req;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.util.List;

/**
 * @author jiangzc
 * @since 2026-04-14
 */
@Getter
@Setter
public class HrParamOrgSettingUpdateVo {
    @ApiModelProperty("参数设置列表")
    private List<SettingItem> settingList;

    @Getter
    @Setter
    @ApiModel("系统参数单项设置")
    public static class SettingItem {

        @ApiModelProperty("设置项key")
        private String paramKey;

        @ApiModelProperty("参数值")
        private String paramValue;

        @ApiModelProperty("设置项类型")
        private Integer paramValueType;
    }

}
