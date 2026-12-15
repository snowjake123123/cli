package com.huake.erp.ad.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 渠道概览卡片响应VO（台账/消费台账顶部）
 *
 * @author 苗朝府
 * @since 2026-07-24
 */
@Getter
@Setter
@ToString
@ApiModel("渠道概览卡片响应")
public class AdChannelCardVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty("渠道ID")
    private Long channelId;

    @ApiModelProperty("渠道编码")
    private String channelCode;

    @ApiModelProperty("渠道名称")
    private String channelName;

    @ApiModelProperty("渠道图标")
    private String icon;

    @ApiModelProperty("平台类型")
    private String platformType;

    @ApiModelProperty("副标题（账号标识）")
    private String subtitle;

    @ApiModelProperty("标签文字")
    private String tagText;

    @ApiModelProperty("标签图标")
    private String tagIcon;

    /** 广告申请数量 */
    @ApiModelProperty("广告申请数量")
    private Integer applyCount;

    /** 计划中数量 */
    @ApiModelProperty("计划中数量")
    private Integer executingCount;

    /** 费用总计（本位币） */
    @ApiModelProperty("费用总计（本位币）")
    private BigDecimal totalAmount;

    @ApiModelProperty("店铺/账号ID（marketing_ad_apply.shop_account_id，VARCHAR 存储）")
    private String shopAccountId;

    @ApiModelProperty("店铺/账号名称")
    private String shopName;

    @ApiModelProperty("服务商名称")
    private String serviceProvider;

    /** 资源数量（素材明细条数） */
    @ApiModelProperty("资源数量")
    private Integer resourceCount;

    /** 是否为当前选中渠道 */
    @ApiModelProperty("是否选中")
    private Boolean selected = false;
}
