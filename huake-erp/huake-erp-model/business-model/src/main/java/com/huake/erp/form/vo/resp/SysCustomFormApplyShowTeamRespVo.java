package com.huake.erp.form.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
/**
 * 团队自定义表单申请可见性状态展示对象
 *
 * @author 杨海生
 * @since 2026-03-12
 */

@Setter
@Getter
@ToString
@ApiModel(value = "SysCustomFormApplyShowTeamRespVo", description = "是否显示团队申请返回")
public class SysCustomFormApplyShowTeamRespVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty("是否显示团队申请")
    private Boolean showTeamApply;
}
