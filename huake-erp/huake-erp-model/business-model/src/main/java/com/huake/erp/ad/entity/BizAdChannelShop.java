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
 * 广告渠道店铺配置表（投放渠道与店铺/账号的绑定关系，供申请单按渠道级联选择店铺）
 *
 * @author 苗朝府
 * @since 2026-07-30
 */
@Getter
@Setter
@ToString(callSuper = true)
@ApiModel("广告渠道店铺配置表")
@TableName("marketing_ad_channel_shop")
public class BizAdChannelShop extends BaseModel {

    @Serial
    private static final long serialVersionUID = 1L;

    @TableId(value = "shop_id", type = IdType.INPUT)
    @ApiModelProperty("配置ID（店铺编号，支持字符串/前导0，用户录入）")
    private String shopId;

    @TableField("channel_id")
    @ApiModelProperty("投放渠道ID（关联 marketing_ad_channel.channel_id）")
    private Long channelId;

    @TableField("channel_code")
    @ApiModelProperty("投放渠道编码（冗余）")
    private String channelCode;

    @TableField("channel_name")
    @ApiModelProperty("投放渠道名称（冗余）")
    private String channelName;

    @TableField("source_way")
    @ApiModelProperty("来源方式（取自客户来源辅助资料）")
    private String sourceWay;

    @TableField("shop_name")
    @ApiModelProperty("店铺/账号名称")
    private String shopName;

    @TableField("shop_account")
    @ApiModelProperty("店铺/账号标识（如 gaimcos-official）")
    private String shopAccount;

    @TableField("brand_product")
    @ApiModelProperty("品牌或产品（GAMICOS/GALOCE/GAIMC）")
    private String brandProduct;

    @TableField("sort_order")
    @ApiModelProperty("排序号")
    private Integer sortOrder;

    @TableField("status")
    @ApiModelProperty("启用状态：0-停用，1-启用")
    private Integer status;

    @TableField("org_id")
    @ApiModelProperty("组织ID（配置归属组织，用于组织隔离）")
    private Long orgId;

    @TableField("remark")
    @ApiModelProperty("备注")
    private String remark;
}
