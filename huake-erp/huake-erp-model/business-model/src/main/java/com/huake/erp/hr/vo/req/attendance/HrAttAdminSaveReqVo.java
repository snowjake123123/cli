package com.huake.erp.hr.vo.req.attendance;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import javax.validation.constraints.NotEmpty;
import java.util.List;

/**
 * 考勤管理员保存请求（名单式：每次提交最新一批，后端整体替换）。
 *
 * @author lwk
 * @since 2026-09-08
 */
@Getter
@Setter
@ApiModel("考勤管理员保存请求")
public class HrAttAdminSaveReqVo {

    @NotEmpty(message = "{NotEmpty.HrAttAdminSaveReqVo.userIds}")
    @ApiModelProperty("管理员用户ID列表，至少一名，整体替换原名单")
    private List<Long> userIds;
}
