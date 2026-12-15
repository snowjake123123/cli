package com.huake.erp.model.edm.vo.umail.req;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serial;
import java.io.Serializable;

/**
 * 邮件营销活动模板变量请求
 *
 * @author 杨海生
 * @since 2026-03-25
 */
@Setter
@Getter
@ApiModel(value = "EdmUmailCampaignVariableReq", description = "邮件营销活动模板变量请求")
public class EdmUmailCampaignVariableReq implements Serializable {

    @Serial
    private static final long serialVersionUID = -8576648791115724350L;

    @ApiModelProperty("变量名称")
    private String name;

    @ApiModelProperty("变量编码")
    private String code;

    @ApiModelProperty("变量类型：0主题 1内容")
    private Integer type;
}
