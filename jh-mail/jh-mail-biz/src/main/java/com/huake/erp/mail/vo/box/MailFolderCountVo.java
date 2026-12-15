package com.huake.erp.mail.vo.box;

import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;

/**
 * 邮箱文件夹数量概览
 *
 * @author xiaokang
 * @since 2024-04-10
 */
@Getter
@Setter
@ToString
@EqualsAndHashCode
public class MailFolderCountVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 5784526829164314442L;

    @ApiModelProperty("邮箱账号id")
    private Long accountId;

    @ApiModelProperty("邮箱文件夹id")
    private Long folderId;

    @ApiModelProperty("邮箱文件夹名称")
    private String folderName;

    @ApiModelProperty("邮箱文件夹完整名称")
    private String folderFullName;

    @ApiModelProperty("邮箱文件夹消息数量")
    private Integer count = 0;

}
