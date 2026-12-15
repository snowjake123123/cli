package com.huake.erp.bo.vo;

import com.baomidou.mybatisplus.annotation.TableId;
import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.util.Date;

/**
 * 商机线索分页返回Vo
 *
 * @author lwk
 * @date 2025/03/08
 */
@ApiModel("商机线索分页返回Vo")
@Setter
@Getter
@ToString(callSuper = true)
public class BoClueBasePageResVo {

    /**
     * 线索主键id
     */
    @TableId
    @ApiModelProperty(name = "clueId", value = "线索主键id")
    private Long clueId;

    /**
     * 商机线索编码
     */
    @ApiModelProperty(name = "clueType", value = "商机线索编码")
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
    private Integer clueLevel;

    /**
     * 线索来源名称
     */
    @ApiModelProperty(name = "sourceName", value = "线索来源名称")
    private String sourceName;

    /**
     * 线索来源方式
     */
    @ApiModelProperty(name = "sourceType", value = "线索来源方式")
    private String sourceType;

    /**
     * 关联客户ID，允许为空
     */
    @ApiModelProperty(name = "customerId", value = "关联客户ID，允许为空")
    private Long customerId;

    /**
     * 客户名称
     */
    @ApiModelProperty(name = "customerName", value = "客户名称")
    private String customerName;

    /**
     * 客户编码
     */
    @ApiModelProperty(name = "customerCode", value = "客户编码")
    private String customerCode;

    /**
     * 联系人名称
     */
    @ApiModelProperty(name = "contactName", value = "联系人名称")
    private String contactName;
    /**
     * 分配人
     */
    @ApiModelProperty(name = "allotBy", value = "分配人")
    private Long allotBy;

    /**
     * 分配人名称
     */
    @ApiModelProperty(name = "allotName", value = "分配人名称")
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
     * 创建人
     */
    @ApiModelProperty(name = "createBy", value = "创建人")
    private Long createBy;

    /**
     * 创建人名称
     */
    @ApiModelProperty(name = "createName", value = "创建人名称")
    private String createName;

    /**
     * 创建时间
     */
    @ApiModelProperty(name = "createTime", value = "创建时间")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date createTime;

    /**
     * 所属人
     */
    @ApiModelProperty(name = "updateBy", value = "所属人")
    private Long updateBy;

    /**
     * 更新时间
     */
    @ApiModelProperty(name = "updateTime", value = "更新时间")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date updateTime;

    /**
     * 组织id
     */
    @ApiModelProperty(name = "orgId", value = "组织id")
    private Long orgId;

    /**
     * 租户id
     */
    @ApiModelProperty(name = "tenantId", value = "租户id")
    private Long tenantId;
}
