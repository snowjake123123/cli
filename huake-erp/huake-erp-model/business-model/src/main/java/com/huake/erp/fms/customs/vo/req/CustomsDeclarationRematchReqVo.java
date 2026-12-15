package com.huake.erp.fms.customs.vo.req;

import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotEmpty;
import javax.validation.constraints.Size;
import java.util.List;

/**
 * 批量重新匹配参数。
 */
@Getter
@Setter
public class CustomsDeclarationRematchReqVo {
    @ApiModelProperty("待重新匹配的报关单 ID 列表，最多 100 条")
    @NotEmpty(message = "{NotEmpty.CustomsDeclarationRematchReqVo.ids}")
    @Size(max = 100, message = "{Size.CustomsDeclarationRematchReqVo.ids}")
    private List<Long> ids;

    @ApiModelProperty("幂等请求号")
    @NotBlank(message = "{NotBlank.CustomsDeclarationRematchReqVo.requestNo}")
    private String requestNo;
}
