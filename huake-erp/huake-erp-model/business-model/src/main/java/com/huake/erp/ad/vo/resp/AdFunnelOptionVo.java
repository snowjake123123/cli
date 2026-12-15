package com.huake.erp.ad.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;

/**
 * 广告申请动态漏斗选项VO（申请人/部门/服务商去重值）
 *
 * @author 苗朝府
 * @since 2026-07-30
 */
@Getter
@Setter
@ToString
@ApiModel("动态漏斗选项")
public class AdFunnelOptionVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty("显示名称")
    private String name;

    @ApiModelProperty("值")
    private String value;
}
