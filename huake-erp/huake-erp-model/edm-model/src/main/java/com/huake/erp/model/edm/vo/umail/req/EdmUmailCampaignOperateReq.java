package com.huake.erp.model.edm.vo.umail.req;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import javax.validation.constraints.NotNull;
import java.io.Serial;
import java.io.Serializable;

/**
 * UMail活动操作请求
 *
 * @author 杨海生
 * @since 2026-03-27
 */
@Setter
@Getter
@ApiModel(value = "EdmUmailCampaignOperateReq", description = "UMail活动操作请求")
public class EdmUmailCampaignOperateReq implements Serializable {

    @Serial
    private static final long serialVersionUID = 3727138472970336178L;

    @NotNull
    @ApiModelProperty(value = "活动ID", required = true)
    private Long id;

    @NotNull
    @ApiModelProperty(value = "操作类型：1-启动，2-暂停，3-恢复，4-停止", required = true)
    private Integer operation;
}
