package com.huake.erp.co.vo.common;

import com.huake.erp.model.base.vo.DownListVo;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;

/**
 * @author yuan.y
 * @version 1.0
 * @since 2024-04-01
 */
@Getter
@Setter
@ToString
@EqualsAndHashCode(callSuper = true)
public class UserDeptExt extends DownListVo {
    @Serial
    private static final long serialVersionUID = 595067200325546544L;

    @ApiModelProperty("是否签到")
    private Boolean signIn;

    @ApiModelProperty("用户受邀状态：1 接受、2 暂定、3 拒绝")
    private Integer invitedStatus;

    @ApiModelProperty("部门或用户类型;0：部门，1：用户")
    private Integer type;

}
