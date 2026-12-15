package com.huake.erp.model.edm.vo.umail.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serial;
import java.io.Serializable;

/**
 * 客群下拉响应Vo
 *
 * @author lwk
 * @since 2026-04-01
 */
@Setter
@Getter
@ApiModel(value = "EdmUmailCustomerGroupDownListVo", description = "客群下拉响应Vo")
public class EdmUmailCustomerGroupDownListVo implements Serializable {

    @Serial
    private static final long serialVersionUID = -4041068668125088686L;

    @ApiModelProperty("客群ID")
    private Long id;

    @ApiModelProperty("客群名称")
    private String name;

    @ApiModelProperty("类型：1静态 2动态")
    private Integer type;

    @ApiModelProperty("邮箱数量")
    private Integer emailCount;

    @ApiModelProperty("是否已经被选择")
    private Boolean selected;
}
