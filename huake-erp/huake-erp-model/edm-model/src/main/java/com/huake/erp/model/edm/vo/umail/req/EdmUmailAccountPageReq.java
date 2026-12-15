package com.huake.erp.model.edm.vo.umail.req;

import com.huake.erp.model.base.vo.PageVO;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serial;
import java.util.List;

/**
 * UMail账号分页查询请求
 *
 * @author lwk
 * @since 2026-01-07
 */
@Data
@EqualsAndHashCode(callSuper = true)
@ApiModel(value = "EdmUmailAccountPageReq", description = "UMail账号分页查询请求")
public class EdmUmailAccountPageReq extends PageVO {

    @Serial
    private static final long serialVersionUID = 115712650120653111L;

    @ApiModelProperty("域名ID列表")
    private List<Long> domainIdList;

    @ApiModelProperty("账号")
    private String account;

    @ApiModelProperty("状态：1正常 0异常")
    private Integer status;
}
