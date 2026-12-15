package com.huake.erp.mail.vo.receive;

import com.huake.erp.mail.enums.MailDispenseTypeEnum;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.constraints.NotEmpty;
import javax.validation.constraints.NotNull;
import java.io.Serial;
import java.io.Serializable;
import java.util.List;


/**
 * @author xiaokang
 * @since 2023-09-21
 */
@Getter
@Setter
@ToString
@EqualsAndHashCode
@ApiModel(value = "MailDispenseReqVo", description = "邮件分发入参VO")
public class MailDispenseReqVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 6783601735977345570L;

    @ApiModelProperty("被分发邮箱账户ids")
    @NotEmpty(message = "{NotEmpty.MailDispenseReqVo.accountIds}")
    private List<Long> accountIds;

    @ApiModelProperty("类型 1-分发")
    @NotNull(message = "{NotNull.MailDispenseReqVo.dispenseType}")
    private Integer dispenseType = MailDispenseTypeEnum.DISPENSE.getKey();


    @ApiModelProperty("分发邮件id 只有收件箱邮件支持分发")
    @NotNull(message = "{NotNull.MailDispenseReqVo.mailId}")
    private Long mailId;

    @ApiModelProperty("分发|归并模式 1-手动 2-自动")
    private Integer dispenseMode = 1;


}
