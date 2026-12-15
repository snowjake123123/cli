package com.huake.erp.model.edm.vo.umail.req;

import com.huake.erp.model.base.vo.PageVO;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serial;

/**
 * UMail活动详情客群分页查询请求
 *
 * @author lwk
 * @since 2026-01-27
 */
@Data
@EqualsAndHashCode(callSuper = true)
@ApiModel(value = "EdmUmailCampaignCustomerGroupPageReq", description = "UMail活动详情客群分页查询请求")
public class EdmUmailCampaignCustomerGroupPageReq extends PageVO {

    @Serial
    private static final long serialVersionUID = -2371333463994451390L;

    @ApiModelProperty("活动id")
    private Long campaignId;

    @ApiModelProperty("source")
    private Integer source;
}
