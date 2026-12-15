package com.huake.erp.model.system.vo.resp;

import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * @author wangkai
 * @since 2023-08-22
 */
@Data
public class SysPrintTemplateResp implements Serializable {
    @Serial
    private static final long serialVersionUID = 601610602158969837L;

    @ApiModelProperty("打印模板id")
    private Long templateId;

    @ApiModelProperty("模板名称")
    private String templateName;
    private Integer templateType;

    @ApiModelProperty("是否默认模板")
    private Boolean isDefault;

    @ApiModelProperty(value = "语言类型 1 中文  2 英文")
    private Integer templateLanguage;

    @ApiModelProperty("关联id")
    private Long relatedId;

    @ApiModelProperty("模板类型 1申报要素 2报关委托书 3装箱单 4商业发票 5报关单 6报关合同")
    private Integer templateDocumentType;

    @ApiModelProperty(value = "是否系统内置")
    private Boolean isSystem;

    @ApiModelProperty("模板状态 0启用1禁用")
    private Integer templateStatus;

    @ApiModelProperty(value = "打印方向 1 竖排 2 横排")
    private Integer printOrientation;
}
