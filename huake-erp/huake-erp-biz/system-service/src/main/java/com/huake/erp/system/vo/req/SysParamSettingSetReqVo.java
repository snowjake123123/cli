package com.huake.erp.system.vo.req;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import javax.validation.constraints.NotBlank;
import java.io.Serial;
import java.io.Serializable;
import java.util.Date;

/**
 * 系统参数保存请求。
 *
 * <p>该对象保留旧页面提交的展示字段以兼容 JSON，但组织、租户、参数类型和隐藏状态
 * 只由服务端决定，Controller 不再直接接收持久化实体。</p>
 *
 * @author 杨海生
 * @since 2026-08-06
 */
@Getter
@Setter
@ApiModel(value = "SysParamSettingSetReqVo", description = "系统参数保存请求")
public class SysParamSettingSetReqVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty("自定义设置 ID，仅用于兼容旧请求，服务端不采信")
    private Long settingId;

    @NotBlank(message = "{NotBlank.SysParamSetting.paramKey}")
    @ApiModelProperty("设置项 key")
    private String paramKey;

    @ApiModelProperty("参数值")
    private String paramValue;

    @ApiModelProperty(hidden = true)
    private Long orgId;

    @ApiModelProperty(hidden = true)
    private Long tenantId;

    @ApiModelProperty(hidden = true)
    private String menuName;

    @ApiModelProperty(hidden = true)
    private String menuKey;

    @ApiModelProperty(hidden = true)
    private String paramLabel;

    @ApiModelProperty(hidden = true)
    private String paramOrder;

    @ApiModelProperty(hidden = true)
    private String paramSubLabel;

    @ApiModelProperty("设置项类型，仅用于兼容旧请求，服务端按参数定义覆盖")
    private Integer paramValueType;

    @ApiModelProperty("旧定时字段，仅兼容请求不采信；本位币请使用专用切换接口")
    private Date scheduledTime;
}
