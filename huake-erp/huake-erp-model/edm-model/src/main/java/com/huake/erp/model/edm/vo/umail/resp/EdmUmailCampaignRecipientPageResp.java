package com.huake.erp.model.edm.vo.umail.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serial;
import java.io.Serializable;

/**
 * 活动发送数弹窗响应
 *
 * @author 杨海生
 * @since 2026-03-26
 */
@Setter
@Getter
@ApiModel(value = "EdmUmailCampaignRecipientPageResp", description = "活动发送数弹窗响应")
public class EdmUmailCampaignRecipientPageResp implements Serializable {

    @Serial
    private static final long serialVersionUID = 5423785891247865312L;

    @ApiModelProperty("邮箱地址")
    private String mail;

    @ApiModelProperty("来源：1客户 2线索 3新增 4导入")
    private Integer source;

    @ApiModelProperty("来源描述")
    private String sourceDesc;
}
