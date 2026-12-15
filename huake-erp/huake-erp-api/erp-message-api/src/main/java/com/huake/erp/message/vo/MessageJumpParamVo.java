package com.huake.erp.message.vo;

import io.swagger.annotations.ApiModelProperty;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;

/**
 * 消息跳转关键字设置
 *
 * @author heyangyang
 * @since 2024-10-06
 */
@Getter
@Setter
@ToString
@AllArgsConstructor
@NoArgsConstructor
public class MessageJumpParamVo implements Serializable {

    @Serial
    private static final long serialVersionUID = -6896233885542664338L;

    @ApiModelProperty("业务id")
    private Long billId;

    @ApiModelProperty("业务类型")
    private Integer billType;

    @ApiModelProperty("编码信息")
    private String keyword;

    @ApiModelProperty(value = "创建人", hidden = true)
    private Long createBy;
}