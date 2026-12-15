package com.huake.erp.model.edm.vo.umail.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;

/**
 * 账号详情响应
 *
 * @author lwk
 * @since 2025-03-16
 */
@Setter
@Getter
@ApiModel(value = "EdmUmailAccountDetailResp", description = "账号详情响应")
public class EdmUmailAccountDetailResp implements Serializable {

    @Serial
    private static final long serialVersionUID = 3066919773222681392L;

    @ApiModelProperty("主键ID")
    private Long id;

    @ApiModelProperty("域名ID")
    private Long domainId;

    @ApiModelProperty("域名")
    private String domainName;

    @ApiModelProperty("账号（不含域名）")
    private String account;

    @ApiModelProperty("完整账号")
    private String fullAccount;

    @ApiModelProperty("显示名称")
    private String displayName;

    @ApiModelProperty("状态：1正常 0异常")
    private Integer status;

    @ApiModelProperty("创建时间")
    private Date createTime;

    @ApiModelProperty("更新时间")
    private Date updateTime;
}
