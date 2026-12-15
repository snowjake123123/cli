package com.huake.erp.fms.customs.vo.req;

import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

/**
 * 电子报关单备注修改参数。
 */
@Getter
@Setter
public class CustomsDeclarationRemarkUpdateReqVo {

    @ApiModelProperty("报关单主表 ID")
    private Long id;

    @ApiModelProperty("备注内容，最多 500 个字符")
    private String remark;
}
