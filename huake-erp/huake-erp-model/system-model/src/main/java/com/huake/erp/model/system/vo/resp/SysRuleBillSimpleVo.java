package com.huake.erp.model.system.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * 简单单据信息VO，仅包含id和名称
 *
 * @author 杨海生
 * @since 2026-02-03
 */
@Data
@ApiModel(value = "SysRuleBillSimpleVo", description = "简单单据信息-仅id和名称")
public class SysRuleBillSimpleVo implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty(value = "单据ID")
    private Long id;

    @ApiModelProperty(value = "单据名称")
    private String billName;

}
