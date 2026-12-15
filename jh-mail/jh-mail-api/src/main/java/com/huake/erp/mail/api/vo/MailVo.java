package com.huake.erp.mail.api.vo;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

import javax.validation.constraints.NotNull;

/**
 * 邮件基础信息VO
 *
 * @author 杨海生
 * @since 2025-8-2
 */
@Getter
@Setter
@ToString
@Builder
@AllArgsConstructor
@NoArgsConstructor
@ApiModel(value = "MailVo", description = "邮件基础信息VO对象")
public class MailVo {

    @ApiModelProperty("邮件ID")
    @NotNull(message = "邮件ID不能为空")
    private Long mailId;

    @ApiModelProperty("分发类型：0-原始，1-分发，2-归并，3-线索")
    @NotNull(message = "分发类型不能为空")
    private Integer dispenseType;

}
