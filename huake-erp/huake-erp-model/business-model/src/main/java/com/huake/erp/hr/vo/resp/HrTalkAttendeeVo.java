package com.huake.erp.hr.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;

/**
 * 面谈旁听人信息
 *
 * @author 杨海生
 * @since 2026-09-05
 */
@Getter
@Setter
@ToString
@ApiModel(value = "HrTalkAttendeeVo", description = "面谈旁听人信息")
public class HrTalkAttendeeVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty("旁听人账号id")
    private Long userId;

    @ApiModelProperty("旁听人姓名")
    private String userName;

    @ApiModelProperty("旁听人账号状态: 0 正常 1 已禁用 2 已删除(R-13 查看态标记,保存请求可不传)")
    private Integer status;
}
