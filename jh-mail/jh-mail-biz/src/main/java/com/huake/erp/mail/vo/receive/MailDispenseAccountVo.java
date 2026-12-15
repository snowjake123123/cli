package com.huake.erp.mail.vo.receive;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;


/**
 * 邮件分发对象vo
 *
 * @author xiaokang
 * @since 2024-05-22
 */
@Getter
@Setter
@ToString
@EqualsAndHashCode
@ApiModel(value = "MailDispenseAccountVo", description = "邮件分发人VO")
public class MailDispenseAccountVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 6783601735977345570L;


    @ApiModelProperty("分发邮件账号ID")
    private Long dispenseAccountId;

    @ApiModelProperty("分发人名称 分发给谁")
    private String dispensePerson;

}
