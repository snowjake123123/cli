package com.huake.erp.mail.vo.account;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;


/**
 * 邮箱账号总览-用户视角
 *
 * @author xiaokang
 * @since 2025-03-31
 */
@Getter
@Setter
@ToString
@ApiModel(value = "MailUserAccountOverviewVo", description = "邮箱账号总览-用户视角")
public class MailUserAccountOverviewVo implements Serializable {

    @Serial
    private static final long serialVersionUID = -828505828210690125L;

    @ApiModelProperty("用户待处理邮件数=收件箱待处理+线索待处理+分发邮件待处理")
    private int unDealNum = 0;

    @ApiModelProperty("用户收件箱未读邮件数=收件箱未读+分发邮件未读")
    private int unReadNum = 0;

    @ApiModelProperty("用户收件箱重要邮件数=收件箱重要+分发邮件重要+线索邮件重要+已发送重要+自定义文件夹重要（仅不含已删除重要）")
    private int redFlagNum = 0;

    @ApiModelProperty("用户线索邮件数=邮件线索未读数")
    private int clueNum = 0;

    @ApiModelProperty(value = "邮箱账号总览")
    private List<MailAccountOverviewVo> accountOverviews = new ArrayList<>();


}
