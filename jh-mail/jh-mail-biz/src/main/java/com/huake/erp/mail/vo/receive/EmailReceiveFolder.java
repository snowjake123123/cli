package com.huake.erp.mail.vo.receive;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;


/**
 * 邮件接收文件夹对象
 *
 * @author xiaokang
 * @since 2023-02-02
 */

@Getter
@Setter
@ToString
@ApiModel(value = "EmailReceiveFolder", description = "邮件接收文件夹对象")
public class EmailReceiveFolder {

    @ApiModelProperty("未读邮件数")
    private int unreadMessageCount;

    @ApiModelProperty("删除邮件数")
    private int deletedMessageCount;

    @ApiModelProperty("新邮件数")
    private int newMessageCount;

    @ApiModelProperty("邮件总数")
    private int messageCount;
}
