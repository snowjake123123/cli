package com.huake.erp.user.vo.resp;

import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;

/**
 * 用户领导映射
 *
 * @author kimi
 * @since 2023-05-26
 **/
@Setter
@Getter
@ToString
@EqualsAndHashCode
public class SysUserLeaderRespVo implements Serializable {
    @Serial
    private static final long serialVersionUID = -1740701982113261037L;

    @ApiModelProperty("id")
    private Long userId;

    @ApiModelProperty("领导id")
    private Long leaderId;

    public SysUserLeaderRespVo(Long userId, Long leaderId) {
        this.userId = userId;
        this.leaderId = leaderId;
    }
}
