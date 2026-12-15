package com.huake.erp.mail.vo.account;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;

/**
 * 文件夹邮件未读数
 *
 * @author xiaokang
 * @since 2025-11-12
 */
@Getter
@Setter
@ToString
@EqualsAndHashCode
@ApiModel(value = "MailFolderUnReadCountVo", description = "MailFolderUnReadCountVo 对象")
public class MailFolderUnReadCountVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 4281423794015808825L;

    @ApiModelProperty("邮箱账号ID")
    private Long accountId;

    @ApiModelProperty("文件夹邮件未读数")
    private int unReadNum = 0;

    @ApiModelProperty("文件夹ID")
    private Long folderId;


}
