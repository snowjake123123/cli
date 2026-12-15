package com.huake.erp.mail.vo.black;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.Valid;
import java.util.List;

/**
 * 邮箱黑名单查询入参
 *
 * @author xiaokang
 * @since 2024-10-30
 */
@Getter
@Setter
@ToString
@ApiModel(value = "MailBlackReqVo", description = "邮箱黑名单入参vo")
public class MailBlackReqVo {

    @ApiModelProperty("邮件黑名单")
    @Valid
    private List<MailBlackRespVo> mailAddress;

}
