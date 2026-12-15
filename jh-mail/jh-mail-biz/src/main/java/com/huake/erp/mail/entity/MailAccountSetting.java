package com.huake.erp.mail.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.huake.erp.mail.enums.MailAccounCleanCycleEnum;
import com.huake.erp.mail.enums.MailRestrictArchiveTypeEnum;
import com.huake.erp.mail.api.enums.MailSettingTypeEnum;
import com.huake.erp.model.base.model.BaseModel;
import com.huake.erp.model.base.validation.UpdateGroup;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import java.io.Serial;

/**
 * 邮箱账号设置(限制建档、建档例外、黑名单、自动清理）(MailAccountSetting)实体类
 *
 * @author sunxk
 * @since 2023-02-02
 */

@Getter
@Setter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@TableName(value = "mail_account_setting")
@ApiModel(value = "MailAccountSetting", description = "邮箱账号设置(限制建档、建档例外、黑名单、自动清理）")
public class MailAccountSetting extends BaseModel {

    @Serial
    private static final long serialVersionUID = -522926282141339454L;

    @ApiModelProperty("id")
    @TableId
    @NotNull(groups = {UpdateGroup.class}, message = "{NotNull.MailAccountSetting.id}")
    private Long id;

    @ApiModelProperty("邮箱账号id")
    private Long mailAccountId;

    @ApiModelProperty("邮箱账号")
    @NotBlank(message = "{NotBlank.MailAccountSetting.mailAccount}")
    private String mailAccount;

    /**
     * @see MailSettingTypeEnum
     */
    @ApiModelProperty("业务类型 0-限制建档 1-建档例外 2-黑名单 3-自动清理")
    @NotNull(message = "{NotNull.MailAccountSetting.type}")
    private Integer type;

    /**
     * @see MailRestrictArchiveTypeEnum
     */
    @ApiModelProperty("限制建档类型 0-系统预置 1-内部邮箱 2-用户录入")
    private Integer restrictArchiveType;

    @ApiModelProperty("是否内置")
    private Boolean isBuildIn;

    /**
     * @see MailAccounCleanCycleEnum
     */
    @ApiModelProperty("清理周期")
    private Integer clearCycle;

    @ApiModelProperty("备注")
    private String remarks;

    @ApiModelProperty("所属组织id")
    private Long orgId;


}


