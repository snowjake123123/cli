package com.huake.erp.model.edm.vo.umail.resp;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serial;
import java.io.Serializable;

/**
 * 营销活动列表响应（分页结果 + 统计更新时间）
 *
 * @author 杨海生
 * @since 2026-03-26
 */
@Setter
@Getter
@ApiModel(value = "EdmUmailCampaignListResp", description = "营销活动列表响应")
public class EdmUmailCampaignListResp implements Serializable {

    @Serial
    private static final long serialVersionUID = -4812635297118645832L;

    @ApiModelProperty("分页结果")
    private Page<EdmUmailCampaignPageResp> page;

    @ApiModelProperty("统计更新时间")
    private String statRefreshTime;
}
