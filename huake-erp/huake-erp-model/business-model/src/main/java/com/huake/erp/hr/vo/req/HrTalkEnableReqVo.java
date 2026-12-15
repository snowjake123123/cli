package com.huake.erp.hr.vo.req;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.constraints.NotNull;
import java.io.Serial;
import java.io.Serializable;

/**
 * 面谈模板/规则启停请求（行内开关；模板被启用规则引用时禁用由服务端拦截）
 *
 * @author 杨海生
 * @since 2026-09-14
 */
@Getter
@Setter
@ToString
@ApiModel(value = "HrTalkEnableReqVo", description = "面谈模板/规则启停请求")
public class HrTalkEnableReqVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @NotNull(message = "id不能为空")
    @ApiModelProperty("模板/规则id")
    private Long id;

    @NotNull(message = "启用状态不能为空")
    @ApiModelProperty("启用状态: 1 启用 2 禁用/停用")
    private Integer enableStatus;
}
