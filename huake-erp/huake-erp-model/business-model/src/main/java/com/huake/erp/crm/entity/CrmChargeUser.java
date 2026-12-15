package com.huake.erp.crm.entity;

import cn.hutool.core.date.DatePattern;
import cn.hutool.core.date.DateUtil;
import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.extension.handlers.JacksonTypeHandler;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.huake.erp.model.base.i18n.I18nParam;
import com.huake.erp.model.base.model.BaseModel;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import org.apache.commons.lang3.StringUtils;

import java.io.Serial;
import java.util.Date;
import java.util.Objects;

/**
 * crm_charge_user
 *
 * @author heyangyang
 * @since 2022-11-30
 */
@Setter
@Getter
@EqualsAndHashCode(callSuper = true)
@TableName(value = "crm_charge_user")
@ApiModel(value = "CrmChargeUser", description = "分管人信息")
public class CrmChargeUser extends BaseModel {

    @Serial
    private static final long serialVersionUID = 1L;
    /**
     * 主键id
     */
    @ApiModelProperty("主键id")
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;
    /**
     * 客户id
     */
    @ApiModelProperty("客户id")
    private Long customerId;
    /**
     * 用户id
     */
    @ApiModelProperty("用户id")
    private Long userId;

    @ApiModelProperty("分管人姓名")
    private String userName;
    /**
     * 释放原因
     */
    @ApiModelProperty("释放原因")
    private String freeReason;

    @ApiModelProperty(value = "free_reason_i18n")
    @TableField(value = "free_reason_i18n", typeHandler = JacksonTypeHandler.class)
    private I18nParam freeReasonI18n;

    /**
     * 联系时间
     */
    @ApiModelProperty("联系时间")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date contactTime;

    /**
     * 计算的联系时间
     */
    @ApiModelProperty("计算的联系时间")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date calculatedContactTime;

    /**
     * 成交时间
     */
    @ApiModelProperty("成交时间")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date dealTime;

    /**
     * 计算的成交时间
     */
    @ApiModelProperty("计算的成交时间")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date calculatedDealTime;

    /**
     * 是否待跟进 : true 是 false 否
     */
    @TableField(value = "is_followed_up")
    private Boolean followedUp;

    /**
     * 是否待跟进 : true 是 false 否
     */
    @TableField(value = "is_last_person_charge")
    private Boolean lastPersonCharge;

    /**
     * 本次分管关系的业务生效时间；无法确认的存量关系保持空值。
     */
    private Date assignedAt;

    /**
     * 同一分管行复用时递增的关系代次。
     */
    private Long assignmentVersion;

    /**
     * 待跟进投影并发版本。
     */
    private Long followupVersion;

    /**
     * 待跟进类型: 0 新增客户 1 未成交客户 未跟进 2 未成交客户 未下单 3 成交客户 无跟进 4 成交客户 未新增订单 5 指导建议
     */
    @TableField(value = "followed_up_type")
    private Integer followedUpType;

    /**
     * 跟进原因
     */
    @TableField(value = "followed_up_reason")
    private String followedUpReason;

    /**
     * 国际化参数
     */
    @TableField(value = "followed_up_reason_i18n", typeHandler = JacksonTypeHandler.class)
    private I18nParam followedUpReasonI18n;

    /**
     * 释放日期
     */
    @ApiModelProperty("释放日期")
    private Date releaseDate;

    /**
     * 组织id
     */
    @ApiModelProperty("组织id")
    private Long orgId;

    @ApiModelProperty(value = "更新人", hidden = true)
    @TableField(fill = FieldFill.DEFAULT)
    private Long updateBy;

    /**
     * 公海预警提示信息关键字调整
     *
     * @return 关键字分组组装信息
     */
    public String getFollowedUpDescJob() {
        if (Objects.isNull(userId) || StringUtils.isBlank(followedUpReason) || Objects.isNull(releaseDate)) {
            return StringUtils.EMPTY;
        }
        return String.valueOf(userId).concat(followedUpReason)
                .concat(DateUtil.format(releaseDate, DatePattern.NORM_DATETIME_MS_FORMAT));
    }
}
