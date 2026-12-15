package com.huake.erp.hr.entity.recruit;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.huake.erp.model.base.model.BaseModel;
import com.huake.erp.model.base.validation.UpdateGroup;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import java.io.Serial;

/**
 * offer模板信息
 *
 * @author rex
 * @since 2025-02-27
 */

@Getter
@Setter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@TableName(value = "recruit_offer_template")
@ApiModel(value = "RecruitOfferTemplate", description = "offer模板信息表")
public class RecruitOfferTemplate extends BaseModel {

    @Serial
    private static final long serialVersionUID = -3563089153113808205L;

    @ApiModelProperty("模板id")
    @TableId
    @NotNull(groups = {UpdateGroup.class}, message = "{NotNull.RecruitOfferTemplate.templateId}")
    private Long templateId;

    @ApiModelProperty("模板名称")
    @NotBlank(message = "{NotBlank.RecruitOfferTemplate.templateName}")
    private String templateName;

    @ApiModelProperty("模板内容")
    @NotBlank(message = "{NotBlank.RecruitOfferTemplate.templateContent}")
    private String templateContent;

    @ApiModelProperty("所属组织id")
    private Long orgId;

}

