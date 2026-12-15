package com.huake.erp.system.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serial;
import java.io.Serializable;

/**
 * 组织本位币候选币别响应。
 *
 * @author 杨海生
 * @since 2026-10-13
 */
@Getter
@Setter
@ApiModel(value = "OrgBaseCurrencyCandidateVo", description = "组织本位币候选币别")
public class OrgBaseCurrencyCandidateVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 币别英文简称(本位币参数值)
     */
    @ApiModelProperty(value = "币别英文简称(参数值)")
    private String enName;

    /**
     * 币别中文名称
     */
    @ApiModelProperty(value = "币别中文名称")
    private String cnName;

    /**
     * 币别符号
     */
    @ApiModelProperty(value = "币别符号")
    private String currencySymbol;
}
