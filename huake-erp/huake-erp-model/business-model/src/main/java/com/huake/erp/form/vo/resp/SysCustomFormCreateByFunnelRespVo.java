package com.huake.erp.form.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;

/**
 * 自定义表单创建人漏斗统计视图对象
 *
 * @author 杨海生
 * @since 2026-04-07
 */
@Setter
@Getter
@ToString
@ApiModel(value = "SysCustomFormCreateByFunnelRespVo", description = "创建人漏斗返回")
public class SysCustomFormCreateByFunnelRespVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty("创建人ID")
    private Long createBy;

    @ApiModelProperty("创建人")
    private String createName;

    @ApiModelProperty("数量")
    private Long count;
}
