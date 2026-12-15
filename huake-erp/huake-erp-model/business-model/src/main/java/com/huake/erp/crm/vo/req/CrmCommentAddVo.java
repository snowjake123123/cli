package com.huake.erp.crm.vo.req;


import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.constraints.NotNull;

/**
 * 新增客户相关点评信息视图对象
 *
 * @author code-y
 * @version 1.0
 * @since 2022-11-29
 */
@Getter
@Setter
@ToString
@ApiModel(value = "CrmCommentAddVo")
public class CrmCommentAddVo {

    /**
     * 客户id
     */
    @ApiModelProperty("客户id")
    @NotNull(message = "{NotNull.CrmCommentAddVo.customerId}")
    @JsonSerialize(using = ToStringSerializer.class)
    private Long customerId;

    /**
     * 点评内容
     */
    @ApiModelProperty("点评内容")
    private String commentContent;

}
