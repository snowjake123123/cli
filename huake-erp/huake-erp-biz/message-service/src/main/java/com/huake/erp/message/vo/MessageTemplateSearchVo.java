package com.huake.erp.message.vo;

import com.huake.erp.model.base.vo.PageVO;
import io.swagger.annotations.ApiModelProperty;
import lombok.AllArgsConstructor;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

import javax.validation.constraints.NotNull;

/**
 * 弹窗消息格式
 *
 * @author xiaokang
 * @since 2023-04-06
 */
@Getter
@Setter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@AllArgsConstructor
@NoArgsConstructor
public class MessageTemplateSearchVo extends PageVO {

    @ApiModelProperty("模板消息类型")
    @NotNull(message = "{NotNull.MessageTemplateSearchVo.messageType}")
    private Integer messageType;

}
