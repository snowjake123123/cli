package com.huake.erp.model.base.vo;

import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serial;
import java.io.Serializable;

@Getter
@Setter
public class BillUpdateTemplateVo implements Serializable {

    @Serial
    private static final long serialVersionUID = -3791885320345600065L;

    /**
     * 单据详情id
     */
    @ApiModelProperty("单据详情id")
    private Long billId;

    /**
     * 单据类型
     */
    @ApiModelProperty("单据类型 对应 BizSourceBillTypeEnum")
    private Integer billType;

    /**
     * 模板名称
     */
    @ApiModelProperty("模板名称")
    private String templateName;

    /**
     * 模板id
     */
    @ApiModelProperty("模板id")
    private Long templateId;
}
