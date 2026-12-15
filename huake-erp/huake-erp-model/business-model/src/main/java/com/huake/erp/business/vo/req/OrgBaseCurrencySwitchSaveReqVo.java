package com.huake.erp.business.vo.req;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import javax.validation.constraints.Positive;
import java.util.Date;

/**
 * 本位币切换计划保存请求，兼容原系统参数字段，组织与租户由服务端确定。
 *
 * @author 杨海生
 * @since 2026-10-19
 */
@Getter
@Setter
@JsonIgnoreProperties(ignoreUnknown = true)
@ApiModel(value = "OrgBaseCurrencySwitchSaveReqVo", description = "本位币切换计划保存请求")
public class OrgBaseCurrencySwitchSaveReqVo {

    /**
     * 原系统参数记录 ID，仅兼容请求，不用于定位切换计划。
     */
    @ApiModelProperty("原系统参数记录ID，不采信")
    private Long settingId;

    /**
     * 设置项，只允许 ORG_BASE_CURRENCY。
     */
    @NotBlank
    @ApiModelProperty(value = "设置项，仅允许ORG_BASE_CURRENCY", required = true)
    private String paramKey;

    /**
     * 目标币别英文代码，例如 USD。
     */
    @NotBlank
    @ApiModelProperty(value = "目标本位币代码", required = true)
    private String paramValue;

    /**
     * 原参数类型，仅兼容请求，不采信。
     */
    @ApiModelProperty("原参数类型，不采信")
    private Integer paramValueType;

    /**
     * 计划执行时间，北京时间，精度到秒；已到期则立即异步执行。
     */
    @NotNull
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    @ApiModelProperty(value = "计划执行时间，yyyy-MM-dd HH:mm:ss，北京时间", required = true)
    private Date scheduledTime;

    /**
     * 待改期记录 ID，为空表示新建或替换计划。
     */
    @Positive
    @ApiModelProperty("切换记录ID，有值时仅修改执行时间")
    private Long switchId;
}
