package com.huake.erp.system.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serial;
import java.io.Serializable;

/**
 * 组织本位币配置状态响应（驱动前端全局本位币标签与切换执行窗口提示）。
 *
 * @author 杨海生
 * @since 2026-10-13
 */
@Getter
@Setter
@ApiModel(value = "OrgBaseCurrencyStateVo", description = "组织本位币配置状态")
public class OrgBaseCurrencyStateVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 当前本位币英文简称
     */
    @ApiModelProperty(value = "当前本位币英文简称")
    private String currentCurrency;

    /**
     * 当前本位币中文名称
     */
    @ApiModelProperty(value = "当前本位币中文名称")
    private String currencyName;

    /**
     * 本位币是否处于切换执行窗口(true=冻结中，业务写入临时拦截)
     */
    @ApiModelProperty(value = "本位币是否处于切换执行窗口(冻结中)")
    private Boolean frozen;

    /**
     * 冻结原因文案(未冻结时为空)
     */
    @ApiModelProperty(value = "冻结原因文案(未冻结时为空)")
    private String frozenReason;
}
