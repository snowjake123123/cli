package com.huake.erp.model.edm.entity.exhibition;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.huake.erp.model.base.model.BaseModel;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.math.BigDecimal;

/**
 * 我的展会服务商关系表。
 *
 * @author 杨海生
 * @since 2026-07-07
 */
@Getter
@Setter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@TableName("marketing_exhibition_provider_rel")
@ApiModel("我的展会服务商关系表")
public class MarketingExhibitionProviderRel extends BaseModel {

    @Serial
    private static final long serialVersionUID = 5802809550095568426L;

    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @ApiModelProperty("主键")
    private Long id;

    @ApiModelProperty("展会ID")
    private Long exhibitionId;

    @ApiModelProperty("届次ID，0表示展会维度")
    private Long exhibitionSessionId;

    @ApiModelProperty("服务商档案ID")
    private Long providerId;

    @ApiModelProperty("服务商编码快照")
    private String providerCode;

    @ApiModelProperty("服务商名称快照")
    private String providerName;

    @ApiModelProperty("服务商联系人ID")
    private Long contactId;

    @ApiModelProperty("联系人")
    private String contactName;

    @ApiModelProperty("联系电话")
    private String contactPhone;

    @ApiModelProperty("联系邮箱")
    private String contactEmail;

    @ApiModelProperty("服务内容")
    private String serviceContent;

    @ApiModelProperty("报价金额")
    private BigDecimal quoteAmount;

    @ApiModelProperty("币别ID")
    private Long currencyId;

    @ApiModelProperty("币别名称")
    private String currencyName;

    @ApiModelProperty("备注")
    private String remark;

    @ApiModelProperty("组织ID")
    private Long orgId;
}
