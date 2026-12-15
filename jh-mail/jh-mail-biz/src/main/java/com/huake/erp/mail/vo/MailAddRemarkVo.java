package com.huake.erp.mail.vo;

import com.huake.erp.mail.enums.MailDispenseTypeEnum;
import com.huake.erp.mail.api.enums.MailFolderBoxEnum;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.constraints.NotEmpty;
import javax.validation.constraints.NotNull;
import java.io.Serial;
import java.io.Serializable;

/**
 * @author xiaokang
 * @since 2023-02-14
 */
@Getter
@Setter
@ToString
@ApiModel(value = "MailAddRemarkVo", description = "MailAddRemarkVo")
public class MailAddRemarkVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1318179379548443481L;

    @ApiModelProperty("邮件id")
    @NotNull(message = "{NotNull.MailAddRemarkVo.mailId}")
    private Long mailId;

    @ApiModelProperty("备注信息")
    @NotEmpty(message = "{NotEmpty.MailAddRemarkVo.remarks}")
    private String remarks;

    /**
     * @see MailFolderBoxEnum
     */
    @ApiModelProperty("邮件类型 1-收件 2-发件")
    @NotNull(message = "{NotNull.MailAddRemarkVo.mailType}")
    private Integer mailType;

    /**
     * @see MailDispenseTypeEnum
     */
    @ApiModelProperty("类型 0-原始 1-分发 3-线索")
    @NotNull
    private Integer dispenseType;

}
