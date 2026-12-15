package com.huake.erp.user.vo.resp;

import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;

/**
 * 部门对应的人员信息
 *
 * @author heyangyang
 * @since 2024-12-21
 */
@Getter
@Setter
public class SysDeptUserRespVo implements Serializable {

    @ApiModelProperty("部门id")
    private Long deptId;

    @ApiModelProperty("人员id")
    private Long userId;

    @ApiModelProperty("用户姓名")
    private String userName;

}
