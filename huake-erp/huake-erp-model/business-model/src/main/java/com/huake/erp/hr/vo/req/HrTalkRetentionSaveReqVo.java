package com.huake.erp.hr.vo.req;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.constraints.NotNull;
import java.io.Serial;
import java.io.Serializable;

/**
 * 面谈记录保留年限保存请求（全局设置，仅面谈配置修改权限可改，GGXM-2771 重构 B11）
 *
 * @author 杨海生
 * @since 2026-09-14
 */
@Getter
@Setter
@ToString
@ApiModel(value = "HrTalkRetentionSaveReqVo", description = "面谈记录保留年限保存请求")
public class HrTalkRetentionSaveReqVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 面谈记录保留年限，允许 1/2/3/4/5 年。
     */
    @NotNull(message = "保留年限不能为空")
    @ApiModelProperty("保留年限(仅可 1/2/3/4/5 年,服务端校验)")
    private Integer retainYears;
}
