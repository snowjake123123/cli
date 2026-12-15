package com.huake.erp.wms.vo.req;

import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;
import java.util.List;

/**
 * @author jiangzc
 * @since 2025-12-08
 */
@Getter
@Setter
public class WmsDeclarationDocumentPdSettingInfo implements Serializable {

    @ApiModelProperty("产品id")
    private Long pdId;

    @ApiModelProperty("产品海关中文名称，不存在则展示产品名称")
    private String pdCnName;

    @ApiModelProperty("产品信息内容")
    private String pdCnNameContent;

    @ApiModelProperty("单证要素设置信息")
    private List<SettingInfo> settingInfos;


    @Getter
    @Setter
    public static class SettingInfo {
        @ApiModelProperty(value = "申报要素名称")
        private String settingName;

        @ApiModelProperty(value = "申报要素对应内容")
        private String settingDesc;

        @ApiModelProperty(value = "排序")
        private Integer sort;
    }
}
