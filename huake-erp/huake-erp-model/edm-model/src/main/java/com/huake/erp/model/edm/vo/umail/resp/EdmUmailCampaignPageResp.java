package com.huake.erp.model.edm.vo.umail.resp;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.huake.erp.model.base.annotation.BigDecimalCustomize;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import java.util.Date;

/**
 * 营销活动分页响应
 *
 * @author lwk
 * @since 2026-03-20
 */
@Setter
@Getter
@ApiModel(value = "EdmUmailCampaignPageResp", description = "营销活动分页响应")
public class EdmUmailCampaignPageResp implements Serializable {

    @Serial
    private static final long serialVersionUID = -2041068668125088686L;

    @ApiModelProperty("活动ID")
    private Long id;

    @ApiModelProperty("活动编号")
    private String code;

    @ApiModelProperty("活动主题")
    private String name;

    @ApiModelProperty("AB测试开关：0否1是")
    private Integer abEnabled;

    @ApiModelProperty("开始时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm", timezone = "GMT+8")
    private Date sendTime;

    @ApiModelProperty("活动状态：0草稿 1发送中 2已暂停 3已结束")
    private Integer status;

    @ApiModelProperty("发送进度")
    private Integer progress;

    @ApiModelProperty("发送数")
    private Integer sendCount;

    @ApiModelProperty("送达数")
    private Integer successCount;

    @ApiModelProperty("成功率")
    @BigDecimalCustomize(scale = 2)
    private BigDecimal successRate;

    @ApiModelProperty("打开数")
    private Integer openCount;

    @ApiModelProperty("打开率")
    @BigDecimalCustomize(scale = 2)
    private BigDecimal openRate;

    @ApiModelProperty("点击数")
    private Integer clickCount;

    @ApiModelProperty("点击率")
    @BigDecimalCustomize(scale = 2)
    private BigDecimal clickRate;

    @ApiModelProperty("退订数")
    private Integer subCount;

    @ApiModelProperty("退订数")
    private Integer unsubCount;

    @ApiModelProperty("创建人")
    private Long createBy;

    @ApiModelProperty("创建人名称")
    private String createByName;

    @ApiModelProperty("创建时间")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date createTime;
}
