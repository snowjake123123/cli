package com.huake.erp.ad.vo.resp;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;

/**
 * 广告渠道店铺配置分页/列表返回VO
 *
 * @author 苗朝府
 * @since 2026-07-30
 */
@Getter
@Setter
@ToString
@ApiModel("广告渠道店铺配置返回VO")
public class AdChannelShopPageVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty("配置ID（店铺编号，支持字符串/前导0）")
    private String shopId;

    @ApiModelProperty("投放渠道ID")
    private Long channelId;

    @ApiModelProperty("投放渠道名称")
    private String channelName;

    @ApiModelProperty("来源方式（取自客户来源辅助资料）")
    private String sourceWay;

    @ApiModelProperty("店铺/账号名称")
    private String shopName;

    @ApiModelProperty("店铺/账号标识")
    private String shopAccount;

    @ApiModelProperty("品牌或产品")
    private String brandProduct;

    @ApiModelProperty("排序号")
    private Integer sortOrder;

    @ApiModelProperty("启用状态：0-停用，1-启用")
    private Integer status;

    @ApiModelProperty("备注")
    private String remark;

    @ApiModelProperty("创建人")
    private String createByName;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    @ApiModelProperty("创建时间")
    private Date createTime;
}
