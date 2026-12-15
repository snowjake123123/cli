package com.huake.erp.form.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
/**
 * 自定义表单申请人漏斗统计视图对象
 *
 * @author 杨海生
 * @since 2026-03-12
 */

@Setter
@Getter
@ToString
@ApiModel(value = "SysCustomFormApplyPreparedByFunnelRespVo", description = "申请人漏斗返回")
public class SysCustomFormApplyPreparedByFunnelRespVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty("申请人ID")
    private Long preparedBy;

    @ApiModelProperty("申请人")
    private String preparedName;

    @ApiModelProperty("数量")
    private Long count;
}
