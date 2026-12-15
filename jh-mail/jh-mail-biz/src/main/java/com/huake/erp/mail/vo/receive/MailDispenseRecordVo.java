package com.huake.erp.mail.vo.receive;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;


/**
 * @author xiaokang
 * @since 2024-07-22
 */
@Getter
@Setter
@ToString
@ApiModel(value = "MailDispenseRecordVo", description = "邮件分发人VO")
public class MailDispenseRecordVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 6783601735977345570L;

    @ApiModelProperty("分发ID")
    private Long dispenseId;

    @ApiModelProperty("被分发邮件账号ID")
    private Long dispenseAccountId;

    @ApiModelProperty("被分发人名称 分发给谁")
    private String dispensePerson;

    @ApiModelProperty("分发类型 1-分发进来 2-分发出去 3-无操作权限")
    private Integer recordType;

    @ApiModelProperty("分发类型")
    private String recordTypeStr;

    @ApiModelProperty("类型 1-分发 2-归并 3-线索")
    private Integer dispenseType;

    @ApiModelProperty("源邮件ID")
    private Long sourceMailId;

    @ApiModelProperty("邮件主题")
    private String sourceMailSubject;

    @ApiModelProperty("发件人邮箱")
    private String sourceFromAddress;

    @ApiModelProperty("分发人id 谁分发的")
    private Long sourcePersonId;

    @ApiModelProperty("分发人 谁分发的")
    private String sourcePerson;

    @ApiModelProperty("分发人邮箱 谁分发的")
    private String sourceAccount;

    @ApiModelProperty("邮件发送时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date sendDate;

    @ApiModelProperty("邮件分发时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date dispenseDate;

    @ApiModelProperty("邮件分发状态 0-分发 1-撤回")
    private Integer dispenseStatus;

    public String getRecordTypeStr() {
        if (recordType == null) {
            return null;
        }
        if (recordType == 1) {
            return "分发进来";
        }
        if (recordType == 2) {
            return "分发出去";
        }
        return null;
    }
}
