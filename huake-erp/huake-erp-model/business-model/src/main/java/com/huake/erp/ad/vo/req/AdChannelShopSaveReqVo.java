package com.huake.erp.ad.vo.req;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.constraints.NotBlank;
import java.io.Serial;
import java.io.Serializable;

/**
 * 广告渠道店铺配置保存/更新请求VO
 *
 * @author 苗朝府
 * @since 2026-07-30
 */
@Getter
@Setter
@ToString
@ApiModel("广告渠道店铺配置保存参数")
public class AdChannelShopSaveReqVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty("配置ID（店铺编号，支持字符串/前导0；新增/编辑均必填）")
    private String shopId;

    @ApiModelProperty("是否编辑模式：true-编辑已有配置，false-新增（新增时若 shopId 已存在则报错）")
    private Boolean isEdit;

    @ApiModelProperty("投放渠道ID（可空，兼容旧数据）")
    private Long channelId;

    @NotBlank(message = "店铺名称不能为空")
    @ApiModelProperty("店铺名称")
    private String shopName;

    @NotBlank(message = "渠道名称不能为空")
    @ApiModelProperty("渠道名称（来源渠道，取自客户来源辅助资料）")
    private String channelName;

    @NotBlank(message = "来源方式不能为空")
    @ApiModelProperty("来源方式（取自客户来源辅助资料）")
    private String sourceWay;

    @ApiModelProperty("店铺/账号标识")
    private String shopAccount;

    @ApiModelProperty("品牌或产品")
    private String brandProduct;

    @ApiModelProperty("排序号")
    private Integer sortOrder;

    @ApiModelProperty("启用状态：0-停用，1-启用（默认1）")
    private Integer status = 1;

    @ApiModelProperty("备注")
    private String remark;
}
