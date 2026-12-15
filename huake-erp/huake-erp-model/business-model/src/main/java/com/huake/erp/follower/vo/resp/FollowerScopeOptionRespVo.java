package com.huake.erp.follower.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * 跟单范围选项响应VO
 *
 * @author system
 * @since 2026-04-10
 */
@Getter
@Setter
@ApiModel(value = "FollowerScopeOptionRespVo", description = "跟单范围选项响应VO")
public class FollowerScopeOptionRespVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty("供应链单据类型列表")
    private List<ScopeOptionVo> supplyChainOptions;

    @ApiModelProperty("物流报关单据类型列表")
    private List<ScopeOptionVo> logisticsOptions;

    /**
     * 范围选项VO
     */
    @Getter
    @Setter
    @ApiModel(value = "ScopeOptionVo", description = "范围选项VO")
    public static class ScopeOptionVo implements Serializable {

        @Serial
        private static final long serialVersionUID = 1L;

        @ApiModelProperty("单据类型")
        private Integer billType;

        @ApiModelProperty("编码")
        private String code;

        @ApiModelProperty("名称")
        private String name;

        @ApiModelProperty("国际化键")
        private String i18nKey;

        @ApiModelProperty("是否默认选中")
        private Boolean defaultSelected;
    }
}
