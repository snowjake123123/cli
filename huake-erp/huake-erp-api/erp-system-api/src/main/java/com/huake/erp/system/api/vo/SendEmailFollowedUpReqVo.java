package com.huake.erp.system.api.vo;

import com.huake.erp.model.system.vo.mail.MailFollowedVo;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.util.Date;
import java.util.List;

/**
 * @author 杨海生
 * @since  2025-07-11
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@ApiModel("发送邮件待跟进请求")
public class SendEmailFollowedUpReqVo implements Serializable {

    @ApiModelProperty("组织id")
    private Long orgId;

    @ApiModelProperty("租户id")
    private Long tenantId;

    @ApiModelProperty("发送用户id")
    private Long userId;

    @ApiModelProperty("邮件处理跟进Vo")
    List<MailFollowedVo> receiveMailFollowedVos;

    @ApiModelProperty("抄送人邮箱")
    List<MailFollowedVo> ccMailFollowedVos;

    @ApiModelProperty("发送邮件时间")
    private Date sendDate;
}
