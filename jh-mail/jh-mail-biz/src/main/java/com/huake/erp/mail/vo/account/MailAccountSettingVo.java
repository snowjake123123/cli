package com.huake.erp.mail.vo.account;

import com.huake.erp.mail.entity.MailAccountSetting;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;

/**
 * @author xiaokang
 * @since 2023-02-03
 */
@Getter
@Setter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@ApiModel(value = "MailAccountSettingVo", description = "MailAccountSettingVo 对象")
public class MailAccountSettingVo extends MailAccountSetting {

    @Serial
    private static final long serialVersionUID = -8063954306215098538L;

    @ApiModelProperty("创建人姓名")
    private String createName;

    @ApiModelProperty("是否内置")
    private Boolean isBuildIn = false;

    @ApiModelProperty("是否可删除")
    private Boolean canRemove = false;
}
