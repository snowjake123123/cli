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

@Getter
@Setter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@TableName("marketing_exhibition_plan_provider")
@ApiModel(description = "参展计划服务商")
public class MarketingExhibitionPlanProvider extends BaseModel {

    @Serial
    private static final long serialVersionUID = -7683436409341133305L;

    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @ApiModelProperty("主键")
    private Long id;

    @ApiModelProperty("计划ID")
    private Long planId;

    @ApiModelProperty("我的展会服务商关系ID")
    private Long exhibitionProviderRelId;

    @ApiModelProperty("服务商档案ID")
    private Long providerId;

    @ApiModelProperty("服务商名称")
    private String providerName;

    @ApiModelProperty("服务商编码")
    private String providerCode;

    @ApiModelProperty("联系人ID")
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

    @ApiModelProperty("币别id")
    private Long currencyId;

    @ApiModelProperty("币种名称")
    private String currencyName;

    @ApiModelProperty("来源")
    private String sourceType;

    @ApiModelProperty("组织ID")
    private Long orgId;
}
