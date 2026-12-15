package com.huake.erp.user.vo.req;

import io.swagger.annotations.ApiModel;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;

/**
 * 邀请链接生成Vo
 *
 * @author lwk
 * @date 2025/09/01
 */
@Getter
@Setter
@ToString
@ApiModel(value = "SysInviteLinkGenerateVo", description = "SysInviteLinkGenerateVo对象")
public class SysInviteLinkGenerateVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 4726632206440003124L;

    /**
     * 邀请链接类型:1-二维码 2-链接
     */
    private Integer type;

    /**
     * 邀请组织id
     */
    private Long orgId;
}
