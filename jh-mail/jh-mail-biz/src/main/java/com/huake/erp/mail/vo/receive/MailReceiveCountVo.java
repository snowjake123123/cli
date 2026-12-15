package com.huake.erp.mail.vo.receive;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;

/**
 * @author alan
 * @since 2024-04-11
 */
@Getter
@Setter
@ToString(callSuper = true)
@ApiModel(value = "MailReceiveCountVo", description = "MailReceiveCountVo 对象")
public class MailReceiveCountVo implements Comparable<MailReceiveCountVo> {

    @Serial
    private static final long serialVersionUID = -2493125384521861097L;

    @ApiModelProperty("所属组织id")
    private Long accountId;

    @ApiModelProperty("邮件接收者")
    private String receiveAddress;

    @ApiModelProperty(value = "租户id")
    private Long tenantId;

    @ApiModelProperty("所属组织id")
    private Long orgId;

    @ApiModelProperty("收件次数")
    private Long receiveCount;


    @ApiModelProperty("分管人")
    private Long userId;

    @Override
    public int compareTo(MailReceiveCountVo o) {
        return Long.compare(this.receiveCount, o.getReceiveCount());
    }
}
