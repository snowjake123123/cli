package com.huake.erp.mail.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;

/**
 * 邮件地址有效性校验记录
 *
 * @author xiaokang
 * @since 2025-05-26
 */
@Setter
@Getter
@ToString
@AllArgsConstructor
@NoArgsConstructor
@TableName(value = "mail_address_verify_record")
@ApiModel(value = "MailAddressVerifyRecord", description = "邮件地址有效性校验记录")
public class MailAddressVerifyRecord implements Serializable {

    @Serial
    private static final long serialVersionUID = 543450229964129383L;

    @ApiModelProperty("邮件地址")
    @TableId(type = IdType.INPUT)
    private String mailAddress;

    @ApiModelProperty("是否有效 -1待确认 0无效 1有效")
    private Integer isValid;

    @ApiModelProperty("校验日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date verifyDate;

    @ApiModelProperty("校验结果")
    private String verifyResult;

    public MailAddressVerifyRecord(String mailAddress) {
        this.mailAddress = mailAddress;
    }
}