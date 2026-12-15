package com.huake.erp.hr.vo.resp.attendance;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

/**
 * 行政考勤-工作签到记录详情响应（PC 管理端，GET /sign-in/{id}）。
 *
 * <p>在 {@link HrAttSignInDetailRespVo} 基础上追加员工头像：PC 管理端需要展示签到人头像，
 * APP 本人详情（GET /sign-in/my/{id}）不展示头像，故不经过本响应。
 * 头像取数口径与绩效评价一致，为账号头像。</p>
 *
 * @author lwk
 * @since 2026-10-13
 */
@Getter
@Setter
@ApiModel("行政考勤-工作签到记录详情响应（PC）")
public class HrAttSignInPcDetailRespVo extends HrAttSignInDetailRespVo {

    private static final long serialVersionUID = 1L;

    @ApiModelProperty("员工头像")
    private String userAvatarPath;
}
