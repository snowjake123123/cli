package com.huake.erp.model.edm.vo.umail.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;

/**
 * 域名详情响应
 *
 * @author lwk
 * @since 2025-03-16
 */
@Setter
@Getter
@ApiModel(value = "EdmUmailDomainDetailResp", description = "域名详情响应")
public class EdmUmailDomainDetailResp implements Serializable {

    @Serial
    private static final long serialVersionUID = -2407065629006924698L;

    @ApiModelProperty("主键ID")
    private Long id;

    @ApiModelProperty("域名")
    private String domain;

    @ApiModelProperty("DKIM值")
    private String dkim;

    @ApiModelProperty("状态：1待验证 2验证通过 3验证失败")
    private Integer status;

    @ApiModelProperty("账号数量")
    private Integer accountCount;

    @ApiModelProperty("创建人")
    private Long createBy;

    @ApiModelProperty("创建时间")
    private Date createTime;

    @ApiModelProperty("更新时间")
    private Date updateTime;
}
