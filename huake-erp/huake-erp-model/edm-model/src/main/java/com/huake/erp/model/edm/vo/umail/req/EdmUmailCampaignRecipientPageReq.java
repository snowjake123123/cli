package com.huake.erp.model.edm.vo.umail.req;

import com.huake.erp.model.base.vo.PageVO;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serial;
import java.util.List;

/**
 * UMail活动收件人分页查询请求
 *
 * @author lwk
 * @since 2026-01-07
 */
@Data
@EqualsAndHashCode(callSuper = true)
@ApiModel(value = "EdmUmailCampaignRecipientPageReq", description = "UMail活动收件人分页查询请求")
public class EdmUmailCampaignRecipientPageReq extends PageVO {

    @Serial
    private static final long serialVersionUID = -2666633256455969967L;

    @ApiModelProperty("邮箱地址搜索")
    private String keyword;

    @ApiModelProperty("来源过滤：1客户 2线索 3新增 4导入")
    private List<Integer> sourceList;
}
