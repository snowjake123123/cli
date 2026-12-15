package com.huake.erp.fms.customs.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * 电子报关单列表关联单据简要响应。
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@ApiModel(value = "CustomsRelatedDocumentSimpleRespVo", description = "电子报关单列表关联单据简要响应")
public class CustomsRelatedDocumentSimpleRespVo {

    @ApiModelProperty("关联目标单据 ID")
    private Long id;

    @ApiModelProperty("关联目标单据编号")
    private String no;
}
