package com.huake.erp.message.vo;

import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;

/**
 * 消息体
 *
 * @author xiaokang
 * @since 2023-10-25
 */
@Getter
@Setter
@ToString
@NoArgsConstructor
public class MessageBodyParam implements Serializable {

    @Serial
    private static final long serialVersionUID = -8211441596708661693L;

    @ApiModelProperty("消息内容 用户消息模板占位符替换内容")
    private transient Object[] contentParams;

    /**
     * @author xiaokang
     * @since 2023-10-25
     */
    public MessageBodyParam(Object[] contentParams) {
        this.contentParams = contentParams;
    }

    public Object[] getArgs() {
        return contentParams;
    }
}
