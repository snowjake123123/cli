package com.huake.erp.mail.vo.black;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.constraints.NotEmpty;
import javax.validation.constraints.NotNull;
import java.util.List;

/**
 * 邮箱添加黑名单入参vo
 *
 * @author xiaokang
 * @since 2024-06-07
 */
@Getter
@Setter
@ToString
@ApiModel(value = "MailBlackAddVo", description = "邮箱添加黑名单入参vo")
public class MailBlackAddVo {

    @ApiModelProperty("邮箱地址")
    @NotEmpty(message = "{NotEmpty.MailBlackAddVo.mailAddress}")
    private List<String> mailAddress;

    @ApiModelProperty("邮件ID")
    @NotNull(message = "{NotNull.MailBlackAddVo.mailId}")
    private Long mailId;

    /**
     * 邮件分发类型
     */
    @ApiModelProperty("邮件分发类型;0：原始邮件，1：线索邮件，3：分发邮件")
    @NotNull(message = "邮件分发类型不能为空")
    private Integer dispenseType;

    @ApiModelProperty("是否删除")
    private Boolean isDelete = false;

    @ApiModelProperty("操作类型")
    private String remarks;

}
