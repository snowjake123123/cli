package com.huake.erp.user.vo.resp;

import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;

/**
 * 岗位以及对应人员信息
 *
 * @author heyangyang
 * @since 2024-12-21
 */
@Getter
@Setter
public class SysPostUserRespVo implements Serializable {

    @ApiModelProperty("岗位id")
    private Long postId;

    @ApiModelProperty("人员id")
    private Long userId;

    @ApiModelProperty("用户姓名")
    private String userName;
}
