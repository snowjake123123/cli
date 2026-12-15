package com.huake.erp.business.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

/**
 * 询价单参与人用户信息响应VO
 *
 * @author 杨海生
 * @since 2026-01-12
 */
@Getter
@Setter
@ToString
@ApiModel("询价单参与人用户信息响应VO")
public class InqParticipantUserVo {

    @ApiModelProperty(value = "用户id")
    private Long userId;

    @ApiModelProperty(value = "用户姓名")
    private String realName;
}
