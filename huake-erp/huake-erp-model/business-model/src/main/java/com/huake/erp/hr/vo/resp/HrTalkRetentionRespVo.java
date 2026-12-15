package com.huake.erp.hr.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;

/**
 * 面谈记录保留年限配置响应（全局设置，默认 3 年，GGXM-2771 重构 B11）
 *
 * @author 杨海生
 * @since 2026-09-14
 */
@Getter
@Setter
@ToString
@ApiModel(value = "HrTalkRetentionRespVo", description = "面谈记录保留年限配置响应")
public class HrTalkRetentionRespVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 面谈记录保留年限，允许 1/2/3/4/5 年，默认 3 年。
     */
    @ApiModelProperty("保留年限(1/2/3/4/5 年,默认3)")
    private Integer retainYears;
}
