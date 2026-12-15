package com.huake.erp.model.system.vo.req;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * @author alan
 * @since 2024-05-22
 */
@Data
@ApiModel(value = "SysPrintDictionaryReq", description = "查询打印单据模板词典vo")
public class SysPrintDictionaryReq implements Serializable {
    @Serial
    private static final long serialVersionUID = -8420940180181947736L;

    @ApiModelProperty("单据ID")
    private Long billId;

    @ApiModelProperty("搜索关键字")
    private String keyword;

}
