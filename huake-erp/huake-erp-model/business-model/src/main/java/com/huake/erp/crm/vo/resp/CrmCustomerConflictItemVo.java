package com.huake.erp.crm.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serial;
import java.io.Serializable;

/**
 * 客户冲突项VO
 *
 * @author lwk
 * @since 2026-02-25
 */
@Getter
@Setter
@ApiModel(value = "CrmCustomerConflictItemVo", description = "客户冲突项VO")
public class CrmCustomerConflictItemVo implements Serializable {

    @Serial
    private static final long serialVersionUID = -9215310180414624962L;

    @ApiModelProperty("冲突字段编码")
    private String field;

    @ApiModelProperty("冲突字段名称")
    private String fieldName;

    @ApiModelProperty("冲突值")
    private String conflictValue;

    @ApiModelProperty("冲突客户数量")
    private Integer customerCount;
}
