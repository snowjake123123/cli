package com.huake.erp.model.system.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;

/**
 * 编码规则分段表(SysCodeRuleSegment)实体类
 *
 * @author xiaokang
 * @since 2025-06-06 16:34:00
 */
@Setter
@Getter
@ToString
@TableName(value = "sys_code_rule_segment")
@ApiModel(value = "SysCodeRuleSegment", description = "编码规则分段表-实体类")
public class SysCodeRuleSegment implements Serializable {

    @Serial
    private static final long serialVersionUID = -54663967200592106L;

    /**
     * 主键ID
     */
    @ApiModelProperty("主键ID")
    @TableId
    private Long segmentId;
    /**
     * 编码规则ID
     */
    @ApiModelProperty("编码规则ID")
    private Long billId;
    /**
     * 分段顺序（从1开始）
     */
    @ApiModelProperty("分段顺序（从1开始）")
    private Integer segmentOrder;
    /**
     * 分段类型 1=固定值 2=日期 3=流水号 4=时间指纹 5=业务熵值
     */
    @ApiModelProperty("分段类型 1=固定值 2=日期 3=流水号 4=时间指纹 5=业务熵值")
    private Integer segmentType;
    /**
     * 主值，如固定值内容
     */
    @ApiModelProperty("主值，如固定值内容、日期格式")
    private String segmentValue;
    /**
     * 分段值等级
     */
    @ApiModelProperty("分段值等级，日期段1、2、3、4、5")
    private Integer segmentLevel;
    /**
     * 重置周期
     */
    @ApiModelProperty("重置周期 仅流水号时需要设置")
    private Integer resetCycle;
    /**
     * 分隔符（本段与下段之间）
     */
    @ApiModelProperty("分隔符（本段与下段之间）")
    private String segmentSeparator;
    /**
     * 编码分段唯一key
     */
    @ApiModelProperty("编码分段唯一key")
    private String uniqueSegmentKey;
    /**
     * 租户ID
     */
    @ApiModelProperty("租户ID")
    private Long tenantId;
    /**
     * 组织ID
     */
    @ApiModelProperty("组织ID")
    private Long orgId;

}