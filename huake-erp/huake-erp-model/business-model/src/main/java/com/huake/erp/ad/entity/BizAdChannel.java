package com.huake.erp.ad.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.huake.erp.model.base.model.BaseModel;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;

/**
 * 广告渠道字典表
 *
 * @author 苗朝府
 * @since 2026-07-24
 */
@Getter
@Setter
@ToString(callSuper = true)
@ApiModel("广告渠道字典表")
@TableName("marketing_ad_channel")
public class BizAdChannel extends BaseModel {

    @Serial
    private static final long serialVersionUID = 1L;

    @TableId(value = "channel_id", type = IdType.ASSIGN_ID)
    @ApiModelProperty("渠道ID")
    private Long channelId;

    @TableField("channel_code")
    @ApiModelProperty("渠道编码")
    private String channelCode;

    @TableField("channel_name")
    @ApiModelProperty("渠道名称")
    private String channelName;

    @TableField("icon")
    @ApiModelProperty("渠道图标标识/URL")
    private String icon;

    @TableField("platform_type")
    @ApiModelProperty("平台类型分类")
    private String platformType;

    @TableField("sort_order")
    @ApiModelProperty("排序号")
    private Integer sortOrder;

    @TableField("subtitle")
    @ApiModelProperty("副标题（账号标识，如 gaimcos-official）")
    private String subtitle;

    @TableField("tag_text")
    @ApiModelProperty("标签文字（如 阿里巴巴官方 / 飞书互动（代运营））")
    private String tagText;

    @TableField("tag_icon")
    @ApiModelProperty("标签图标（emoji 或 icon 名称）")
    private String tagIcon;

    @TableField("status")
    @ApiModelProperty("启用状态：0-停用，1-启用")
    private Integer status;
}
