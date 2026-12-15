package com.huake.erp.fms.customs.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

/**
 * 电子报关单列表中的 ID/名称对象。
 */
@Getter
@Setter
@ApiModel(value = "CustomsIdNameRespVo", description = "电子报关单关联对象")
public class CustomsIdNameRespVo {

    @ApiModelProperty("ID")
    private Long id;

    @ApiModelProperty("名称")
    private String name;

    public CustomsIdNameRespVo() {
    }

    public CustomsIdNameRespVo(Long id, String name) {
        this.id = id;
        this.name = name;
    }
}
