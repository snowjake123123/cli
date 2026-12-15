package com.huake.erp.bo.entity;

import com.baomidou.mybatisplus.annotation.FieldStrategy;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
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
import java.io.Serializable;
import java.util.Date;

/**
 * @Author: rex
 * @Description: Entity
 * @Date: 2025-03-05
 */
@ApiModel("商机线索base 主表")
@Setter
@Getter
@EqualsAndHashCode(callSuper = true)
@ToString(callSuper = true)
@TableName("bo_clue_base")
public class BoClueBase extends BaseModel implements Serializable {

    @Serial
    private static final long serialVersionUID = 4158803874741045200L;

    /**
     * 线索主键id
     */
    @TableId(type = IdType.ASSIGN_ID)
    @ApiModelProperty(name = "clueId", value = "线索主键id")
    private Long clueId;
    /**
     * 商机线索编码
     */
    @ApiModelProperty(name = "clueCode", value = "商机线索编码")
    private String clueCode;
    /**
     * 商机线索类型：1私海 2公海
     */
    @ApiModelProperty(name = "clueType", value = "商机线索类型：1私海 2公海")
    private Integer clueType;

    /**
     * 线索阶段 BoClueStageEnum
     */
    @ApiModelProperty(name = "stage", value = "线索阶段(见: BoClueStageEnum)")
    private Integer stage;

    /**
     * 跟进状态 BoClueTraceStatusEnum
     */
    @ApiModelProperty(name = "traceStatus", value = "跟进状态(见: BoClueTraceStatusEnum)")
    private Integer traceStatus;

    /**
     * 线索内容
     */
    @ApiModelProperty(name = "clueContent", value = "线索内容")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private String clueContent;

    /**
     * 跟进时间
     */
    @ApiModelProperty(name = "lastTraceTime", value = "跟进时间")
    private Date lastTraceTime;

    /**
     * 线索等级
     */
    @ApiModelProperty(name = "clueLevel", value = "线索等级")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private Integer clueLevel;

    /**
     * 线索来源名称
     */
    @ApiModelProperty(name = "sourceName", value = "线索来源名称")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private String sourceName;

    /**
     * 线索来源方式
     */
    @ApiModelProperty(name = "sourceType", value = "线索来源方式")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private String sourceType;

    /**
     * 关联客户ID，允许为空
     */
    @ApiModelProperty(name = "customerId", value = "关联客户ID，允许为空")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private Long customerId;

    /**
     * 原始客户id
     */
    @ApiModelProperty(value = "原始客户id")
    @TableField("original_customer_id")
    private Long originalCustomerId;

    /**
     * 客户名称
     */
    @ApiModelProperty(name = "customerName", value = "客户名称")
    private String customerName;

    /**
     * 客户编码
     */
    @ApiModelProperty(name = "customerCode", value = "客户编码")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private String customerCode;

    @ApiModelProperty(value = "地理区域id")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private Integer regionId;

    @ApiModelProperty(value = "地理区域名称")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private String regionName;

    @ApiModelProperty(value = "所属国家id")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private Integer countryId;

    @ApiModelProperty(value = "所属国家")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private String countryName;

    @ApiModelProperty(value = "所属省份|所在州id")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private Integer provinceId;

    @ApiModelProperty(value = "所属省份|所在州")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private String provinceName;

    /**
     * 城市
     */
    @ApiModelProperty(name = "cityId", value = "城市")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private Integer cityId;

    /**
     * 城市
     */
    @ApiModelProperty(name = "cityName", value = "城市")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private String cityName;
    /**
     * 联系人id
     */
    @ApiModelProperty(name = "contactId", value = "联系人id")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private Long contactId;
    /**
     * 联系人名称
     */
    @ApiModelProperty(name = "contactName", value = "联系人名称")
    private String contactName;

    /**
     * 性别
     */
    @ApiModelProperty(name = "sex", value = "性别")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private String sex;

    /**
     * 职务
     */
    @ApiModelProperty(name = "duty", value = "职务")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private String duty;

    /**
     * 联系电话
     */
    @ApiModelProperty(name = "phone", value = "联系电话")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private String phone;

    /**
     * 邮箱
     */
    @ApiModelProperty(name = "email", value = "邮箱")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private String email;

    /**
     * 分配人
     */
    @ApiModelProperty(name = "allotBy", value = "分配人")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private Long allotBy;

    /**
     * 分配人名称
     */
    @ApiModelProperty(name = "allotName", value = "分配人名称")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private String allotName;

    /**
     * 所属人
     */
    @ApiModelProperty(name = "ownerBy", value = "所属人")
    private Long ownerBy;

    /**
     * 所属人名称
     */
    @ApiModelProperty(name = "ownerName", value = "所属人名称")
    private String ownerName;

    /**
     * 私海来源：0/1/2 创建、分配、领取
     */
    @ApiModelProperty(name = "privateSource", value = "私海来源：0/1/2 创建、分配、领取")
    private Integer privateSource;

    /**
     * 来源时间
     */
    @ApiModelProperty(name = "privateSourceTime", value = "来源时间")
    private Date privateSourceTime;

    /**
     * 组织id
     */
    @ApiModelProperty(name = "orgId", value = "组织id")
    private Long orgId;

    /**
     * 创建人姓名
     */
    @ApiModelProperty("创建人姓名")
    private String createName;
}
