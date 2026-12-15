package com.huake.erp.mail.vo.account;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;

/**
 * @author xiaokang
 * @since 2023-02-03
 */
@Getter
@Setter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@ApiModel(value = "MailAccountOverviewVo", description = "MailAccountOverviewVo 对象")
public class MailAccountOverviewVo extends MailAccountVo {

    @Serial
    private static final long serialVersionUID = 4281423794015808825L;

    /**
     * 是否含自定义文件夹待处理
     */
    @ApiModelProperty("待处理邮件数=(收件箱+自定义文件夹)待处理+线索邮件待处理+分发邮件待处理")
    private int unDealNum = 0;

    @ApiModelProperty("垃圾箱未读邮件数")
    private int junkUnReadNum = 0;

    @ApiModelProperty("分发未读邮件数 前端未使用该字段，仅用作计算常用文件夹未读邮件数")
    private int dispenseUnReadNum = 0;

    @ApiModelProperty("重要邮件数 前端未使用该字段，仅用作计算常用文件夹重要邮件数")
    private int redFlagNum = 0;

    @ApiModelProperty("草稿箱邮件数 账号草稿箱邮件总数量")
    private int draftNum = 0;

    @ApiModelProperty("关联箱邮件数 账号关联箱邮件总数量")
    private int relationNum = 0;

    @ApiModelProperty("已删除邮件数 账号已删除邮件总数量")
    private int deprecatedNum = 0;

    @ApiModelProperty("发送失败邮件数 账号发送失败邮件总数量")
    private int sentFailedCount = 0;


}
