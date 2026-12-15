package com.huake.erp.mail.vo.folder;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;

/**
 * 更新邮件文件夹信息VO
 *
 * @author sunxk
 * @since 2025-01-08
 */
@Getter
@Setter
@ToString
@EqualsAndHashCode
@ApiModel(value = "UpdateMailFolderVo", description = "邮件文件夹信息VO")
public class UpdateMailFolderVo implements Serializable {

    @Serial
    private static final long serialVersionUID = -4334310565392581968L;

    @ApiModelProperty("邮箱账号")
    private Long accountId;

    @ApiModelProperty("收件箱ID")
    private Long inboxFolderId;

    @ApiModelProperty("垃圾箱ID")
    private Long junkFolderId;

    @ApiModelProperty("发件箱ID")
    private Long sendFolderId;

    @ApiModelProperty("收件箱最大UID")
    private Long inboxMaxUid;

    @ApiModelProperty("垃圾箱最大UID")
    private Long junkMaxUid;

    @ApiModelProperty("发件箱最大UID")
    private Long sendMaxUid;
}