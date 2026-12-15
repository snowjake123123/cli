package com.huake.erp.mail.api.vo;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.io.Serializable;

/**
 * 收件数量统计响应结果
 *
 * @author 杨海生
 * @since 2025-7-24
 */
@Data
@ApiModel(value = "CountByReceivedNumVo", description = "收件数量统计响应结果")
public class CountByReceivedNumVo implements Serializable {

    @ApiModelProperty(value = "用户ID")
    private Long id;

    @ApiModelProperty(value = "收件数量")
    private Long value;
}