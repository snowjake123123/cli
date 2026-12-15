package com.huake.erp.model.edm.vo.umail.resp;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.huake.erp.model.edm.entity.umail.EdmUmailCampaignTemplate;
import com.huake.erp.model.edm.entity.umail.EdmUmailCampaignVariableConfig;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;
import java.util.List;

/**
 * 邮件营销活动详情响应
 *
 * @author lwk
 * @since 2025-03-16
 */
@Setter
@Getter
@ApiModel(value = "EdmUmailCampaignDetailResp", description = "邮件营销活动详情响应")
public class EdmUmailCampaignDetailResp implements Serializable {

    @Serial
    private static final long serialVersionUID = 3809984649215083332L;

    @ApiModelProperty("活动ID")
    private Long id;

    @ApiModelProperty("活动编号")
    private String code;

    @ApiModelProperty("活动名称")
    private String name;

    @ApiModelProperty("创建人名称")
    private String createByName;

    @ApiModelProperty("域名类型：1系统域名 2自定义域名")
    private Integer domainType;

    @ApiModelProperty("域名范围：1所有域名 2指定域名")
    private Integer domainScope;

    @ApiModelProperty("账号范围：1所有账号 2指定账号")
    private Integer accountScope;

    @ApiModelProperty("域名ID列表，仅未完成态返回")
    private List<Long> domainIds;

    @ApiModelProperty("发件账号ID列表，仅未完成态返回")
    private List<Long> accountIds;

    @ApiModelProperty("已失效的域名ID列表，仅未完成态返回")
    private List<Long> invalidDomainIds;

    @ApiModelProperty("已失效的账号ID列表，仅未完成态返回")
    private List<Long> invalidAccountIds;

    @ApiModelProperty("状态：0草稿，1发送中，2暂停，3已完成")
    private Integer status;

    @ApiModelProperty("发送时间类型：1立即，2定时，3延迟")
    private Integer sendTimeType;

    @ApiModelProperty("发送时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm", timezone = "GMT+8")
    private Date sendTime;

    @ApiModelProperty("延迟分钟数")
    private Integer delayPeriod;

    @ApiModelProperty("收件时区")
    private String recipientTimeZone;

    @ApiModelProperty("AB测试启用：0否1是")
    private Integer abEnabled;

    @ApiModelProperty("智能优选开关：0否1是")
    private Integer smartOptimizeEnabled;

    @ApiModelProperty("智能优选每隔N封评估一次")
    private Integer smartEvaluateCount;

    @ApiModelProperty("智能优选最终保留模板数")
    private Integer smartKeepTemplateCount;

    @ApiModelProperty("跟踪类型：0不跟踪，1跟踪打开，2跟踪打开+点击")
    private Integer traceType;

    @ApiModelProperty("发送速度（每小时）")
    private Integer sendSpeed;

    @ApiModelProperty("退信重试：0否1是")
    private Integer tryResend;

    @ApiModelProperty("创建人")
    private Long createBy;

    @ApiModelProperty("创建时间")
    private Date createTime;

    @ApiModelProperty("更新时间")
    private Date updateTime;

    @ApiModelProperty("活动模板列表，已完成态和未完成态均返回")
    private List<EdmUmailCampaignTemplate> templates;

    @ApiModelProperty("变量配置列表，仅未完成态返回")
    private List<EdmUmailCampaignVariableConfig> variables;

    @ApiModelProperty("收件人类型：1客群 2自定义")
    private Integer recipientType;

    @ApiModelProperty("收件人筛选条件（JSON格式）")
    private String filter;

    @ApiModelProperty("收件人总数（本次活动约扣营销数），仅未完成态返回")
    private Long recipientCount;

    @ApiModelProperty("预估消耗营销点数，仅未完成态返回")
    private Long estimatedCost;
}
