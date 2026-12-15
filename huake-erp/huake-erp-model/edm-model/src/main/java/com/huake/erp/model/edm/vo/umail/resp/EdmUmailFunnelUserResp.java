package com.huake.erp.model.edm.vo.umail.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serial;
import java.io.Serializable;

/**
 * 漏斗用户简要信息
 *
 * @author 杨海生
 * @since 2026-03-26
 */
@Setter
@Getter
@ApiModel(value = "漏斗用户简要信息")
public class EdmUmailFunnelUserResp implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty("用户ID")
    private Long userId;

    @ApiModelProperty("姓名")
    private String realName;
}
