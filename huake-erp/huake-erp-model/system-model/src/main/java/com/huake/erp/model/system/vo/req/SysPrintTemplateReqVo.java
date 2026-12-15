package com.huake.erp.model.system.vo.req;

import com.huake.erp.model.base.vo.PageVO;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

import java.util.List;

/**
 * 打印模板筛选条件
 *
 * @author kimi
 * @since 2025-09-04
 **/
@Getter
@Setter
@ToString
@NoArgsConstructor
@EqualsAndHashCode(callSuper = true)
@ApiModel(value = "SysPrintTemplateReqVo", description = "SysPrintTemplateReqVo对象")
public class SysPrintTemplateReqVo extends PageVO {

    private static final long serialVersionUID = 712829069231699477L;

    /**
     * 语言版本
     */
    @ApiModelProperty("语言版本漏斗")
    private List<Integer> templateLanguages;

    @ApiModelProperty("模板状态")
    private Integer templateStatus;
    /**
     * 是否默认模板
     */
    @ApiModelProperty("是否默认模板")
    private Integer isDefault;

}

