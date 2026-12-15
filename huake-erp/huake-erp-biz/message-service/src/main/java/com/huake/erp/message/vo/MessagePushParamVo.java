package com.huake.erp.message.vo;

import com.huake.erp.model.base.enums.MessageKeyEnum;
import io.swagger.annotations.ApiModelProperty;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;

/**
 * 消息推送参数
 *
 * @author xiaokang
 * @since 2023-08-11
 */
@Getter
@Setter
@ToString
@AllArgsConstructor
@NoArgsConstructor
public class MessagePushParamVo implements Serializable {

    @Serial
    private static final long serialVersionUID = -8211441596708661693L;

    @ApiModelProperty("消息key枚举")
    private MessageKeyEnum messageKeyEnum;

    @ApiModelProperty("消息推送参数")
    private MessagePushParam pushParam;

}
