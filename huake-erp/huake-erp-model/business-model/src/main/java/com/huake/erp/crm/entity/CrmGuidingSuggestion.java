package com.huake.erp.crm.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.extension.handlers.JacksonTypeHandler;
import com.huake.erp.model.base.i18n.I18nParam;
import com.huake.erp.model.base.model.BaseModel;
import com.huake.erp.model.base.validation.UpdateGroup;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;

import javax.validation.constraints.NotNull;
import javax.validation.constraints.Size;

/**
 * 客户指导建议表
 *
 * @author heyangyang
 * @since 2023-04-10
 */
@Getter
@Setter
@EqualsAndHashCode(callSuper = true)
@TableName(value = "crm_guiding_suggestion", autoResultMap = true)
@ApiModel(value = "CrmGuidingSuggestion对象", description = "客户指导建议表")
public class CrmGuidingSuggestion extends BaseModel {

    private static final long serialVersionUID = 1L;

    /**
     * 指导建议id
     */
    @ApiModelProperty(value = "指导建议id")
    @NotNull(groups = {UpdateGroup.class}, message = "{NotNull.CrmGuidingSuggestion.suggestionId}")
    @TableId(value = "suggestion_id", type = IdType.ASSIGN_ID)
    private Long suggestionId;

    /**
     * 客户id
     */
    @ApiModelProperty(value = "客户id")
    @NotNull(message = "{NotNull.CrmGuidingSuggestion.customerId}")
    @TableField("customer_id")
    private Long customerId;

    /**
     * 主题
     */
    @ApiModelProperty(value = "主题")
    @Size(max = 100, message = "{Size.CrmGuidingSuggestion.theme}")
    @TableField("theme")
    private String theme;

    /**
     * 国际化参数
     */
    @TableField(value = "theme_i18n", typeHandler = JacksonTypeHandler.class)
    private I18nParam themeI18n;

    /**
     * 指导人姓名
     */
    @ApiModelProperty(value = "指导人姓名")
    @TableField("mentor")
    private String mentor;

    /**
     * 指导建议
     */
    @ApiModelProperty(value = "指导建议")
    @Size(max = 500, message = "{Size.CrmGuidingSuggestion.content}")
    @TableField("content")
    private String content;

    @ApiModelProperty("红旗标志")
    private Boolean redFlag = false;

}
