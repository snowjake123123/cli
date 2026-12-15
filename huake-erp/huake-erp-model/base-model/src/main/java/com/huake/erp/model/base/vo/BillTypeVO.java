package com.huake.erp.model.base.vo;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

/**
 * 单据类型响应实体类
 *
 * @author yuan.y
 * @version 1.0
 * @since 2025-10-10
 */
@Getter
@Setter
@ToString
@ApiModel(value = "单据类型响应实体类")
public class BillTypeVO {

    @ApiModelProperty("单据类型")
    private Integer billType;

    @ApiModelProperty("单据名称")
    private String billName;

    public BillTypeVO() {
    }

    public BillTypeVO(Integer billType, String billName) {
        this.billType = billType;
        this.billName = billName;
    }

}
