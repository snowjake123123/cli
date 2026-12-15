package com.huake.erp.business.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

/**
 * 当前组织本位币切换的业务单据限制预检，不代表完整金额预检通过。
 *
 * @author 杨海生
 * @since 2026-11-05
 */
@Getter
@Setter
@ApiModel(value = "OrgBaseCurrencySwitchPrecheckRespVo", description = "本位币切换业务单据限制预检")
public class OrgBaseCurrencySwitchPrecheckRespVo {

    /**
     * 服务端是否开放已有业务单据切换，默认 false。
     */
    @ApiModelProperty("是否开放已有业务单据切换")
    private boolean allowExistingDocuments;

    /**
     * 当前组织是否存在任一范围业务单据，含逻辑删除历史，不限制状态和金额。
     */
    @ApiModelProperty("是否已有业务单据")
    private boolean hasBusinessDocuments;

    /**
     * 仅表示业务单据限制通过，完整汇率/金额预检仍在执行前进行。
     */
    @ApiModelProperty("是否通过业务单据限制")
    private boolean passed;

    /**
     * 未通过时返回国际化业务错误码 16768，通过时为空。
     */
    @ApiModelProperty("限制错误码，通过时为空")
    private Integer errorCode;
}
