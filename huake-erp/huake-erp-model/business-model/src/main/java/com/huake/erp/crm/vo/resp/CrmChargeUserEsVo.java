package com.huake.erp.crm.vo.resp;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import org.springframework.data.annotation.Transient;
import org.springframework.data.elasticsearch.annotations.Document;
import org.springframework.data.elasticsearch.annotations.Field;
import org.springframework.data.elasticsearch.annotations.FieldType;

import java.util.Date;
import java.util.Map;

/**
 * 客户分管人信息Vo
 *
 * @author heyangyang
 * @since 2022-12-05
 */
@Getter
@Setter
@ApiModel(value = "CrmChargeUserEsVo", description = "客户分管人信息Vo")
@Document(indexName = "crm_charge_user", createIndex = false)
public class CrmChargeUserEsVo {
    /**
     * 客户id
     */
    @ApiModelProperty("客户id")
    @Transient
    private Long customerId;
    /**
     * 主键id
     */
    @ApiModelProperty("主键id")
    @Field(type = FieldType.Long)
    private Long id;
    /**
     * 用户id
     */
    @ApiModelProperty("用户id")
    @Field(type = FieldType.Long)
    private Long userId;

    /**
     * 分管代次，用于约束局部同步不能恢复旧归属的期限和原因。
     */
    @Field(type = FieldType.Long)
    private Long assignmentVersion;

    /**
     * 当前分管关系的待跟进期限索引事实，时间以毫秒保存。
     */
    @Field(type = FieldType.Object)
    private Map<String, Object> followupDeadlineFacts;

    /**
     * 是否待跟进 : true 是 false 否
     */
    @ApiModelProperty("是否待跟进 : true 是 false 否")
    @Field(type = FieldType.Boolean)
    private Boolean isFollowedUp;

    /**
     * 是否待跟进 : true 是 false 否
     */
    @ApiModelProperty("是否最后分管人 0 不是 1是e")
    @Field(type = FieldType.Boolean)
    private Boolean isLastPersonCharge;

    /**
     * 待跟进类型: 0 新增客户 1 未成交客户 未跟进 2 未成交客户 未下单 3 成交客户 无跟进 4 成交客户 未新增订单 5 指导建议
     */
    @ApiModelProperty("待跟进类型")
    @Field(type = FieldType.Integer)
    private Integer followedUpType;

    /**
     * 跟进原因
     */
    @ApiModelProperty("跟进原因")
    @Field(type = FieldType.Text)
    private String followedUpReason;

    /**
     * 跟进原因国际化
     */
    @ApiModelProperty("跟进原因国际化")
    @Field(type = FieldType.Keyword, ignoreAbove = 8191)
    private String followedUpReasonI18n;

    /**
     * 释放日期时间戳（用于查询和排序使用）
     */
    @ApiModelProperty("释放日期时间戳")
    @Field(type = FieldType.Long)
    private Long releaseTimeStamp;

    @ApiModelProperty("释放日期")
    @JsonFormat(pattern = "yyyy-MM-dd'T'HH:mm:ss.SSSX", timezone = "GMT+8")
    @Field(type = FieldType.Date, format = {}, pattern = "yyyy-MM-dd'T'HH:mm:ss.SSSX")
    private Date releaseDate;

    @ApiModelProperty("创建日期")
    @JsonFormat(pattern = "yyyy-MM-dd'T'HH:mm:ss.SSSX", timezone = "GMT+8")
    @Field(type = FieldType.Date, format = {}, pattern = "yyyy-MM-dd'T'HH:mm:ss.SSSX")
    private Date createTime;

    /**
     * 用户姓名
     */
    @ApiModelProperty("用户姓名")
    @Field(type = FieldType.Keyword)
    private String userName;

}
