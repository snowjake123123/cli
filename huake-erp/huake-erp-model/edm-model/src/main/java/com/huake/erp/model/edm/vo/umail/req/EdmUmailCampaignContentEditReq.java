package com.huake.erp.model.edm.vo.umail.req;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import javax.validation.Valid;
import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * 营销活动内容编辑请求
 *
 * @author 杨海生
 * @since 2026-03-31
 */
@Setter
@Getter
@ApiModel(value = "EdmUmailCampaignContentEditReq", description = "营销活动内容编辑请求")
public class EdmUmailCampaignContentEditReq implements Serializable {

    @Serial
    private static final long serialVersionUID = 7131338692374432680L;

    @Valid
    @ApiModelProperty("活动模板列表")
    private List<EdmUmailCampaignTemplateReq> templates;
}
