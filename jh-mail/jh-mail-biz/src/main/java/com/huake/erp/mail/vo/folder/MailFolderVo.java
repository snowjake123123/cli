package com.huake.erp.mail.vo.folder;

import com.huake.erp.mail.entity.MailFolderInfo;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;

/**
 * 邮件文件夹信息VO
 *
 * @author sunxk
 * @since 2025-01-08
 */
@Getter
@Setter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@ApiModel(value = "MailFolderVo", description = "邮件文件夹信息VO")
public class MailFolderVo extends MailFolderInfo {

    @Serial
    private static final long serialVersionUID = -4334310565392581968L;

    @ApiModelProperty("邮箱账号")
    private String accountNo;

    @ApiModelProperty("邮箱昵称")
    private String accountNickname;

    @ApiModelProperty("创建人姓名")
    private String createName;

    @ApiModelProperty("测试是否通过")
    private Boolean testPassed = false;
}