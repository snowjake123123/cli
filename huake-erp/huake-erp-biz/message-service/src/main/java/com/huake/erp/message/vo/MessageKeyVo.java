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
 * 弹窗消息格式
 *
 * @author xiaokang
 * @since 2023-04-06
 */
@Getter
@Setter
@ToString
@AllArgsConstructor
@NoArgsConstructor
public class MessageKeyVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 9146257013559236954L;

    /**
     * @see MessageKeyEnum
     */
    @ApiModelProperty("消息key")
    private String msgKey;

    @ApiModelProperty("消息标题")
    private String msgTitle;

    @ApiModelProperty("是否需要跳转")
    private Boolean isJump;

    @ApiModelProperty("业务单据类型")
    private Integer billType;

    @ApiModelProperty("业务单据类型描述")
    private String billTypeDesc;

}
