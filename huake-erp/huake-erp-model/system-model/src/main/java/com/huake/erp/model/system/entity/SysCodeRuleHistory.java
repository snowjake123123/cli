package com.huake.erp.model.system.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;

/**
 * 流水号历史记录表(SysSerialNumberHistory)实体类
 *
 * @author xiaokang
 * @since 2025-06-06 16:36:00
 */
@Setter
@Getter
@ToString(callSuper = true)
@TableName(value = "sys_code_rule_history")
@ApiModel(value = "SysCodeRuleHistory", description = "流水号历史记录表-实体类")
public class SysCodeRuleHistory implements Serializable {

    @Serial
    private static final long serialVersionUID = 760123898907269122L;

    /**
     * 记录ID（MD5哈希值，唯一）
     */
    @ApiModelProperty("记录ID（MD5哈希值，唯一）")
    @TableId(value = "id")
    private Long id;
    /**
     * 记录ID（MD5哈希值，唯一）
     */
    @ApiModelProperty("记录ID（MD5哈希值，唯一）")
    private String recordId;
    /**
     * 编码规则ID
     */
    @TableField(exist = false)
    private Long segmentId;
    /**
     * 编码分段唯一key
     */
    @ApiModelProperty("编码分段唯一key")
    private String uniqueSegmentKey;
    /**
     * 最后一次流水号
     */
    @ApiModelProperty("最后一次流水号")
    private String lastSerialNumber;
    /**
     * 流水号
     */
    @ApiModelProperty("最后一次流水数字")
    private Long lastNumber;
    /**
     * 组织ID
     */
    @ApiModelProperty("组织ID")
    private Long orgId;
    /**
     * 租户ID
     */
    @ApiModelProperty("租户ID")
    private Long tenantId;
    /**
     * 创建时间
     */
    @ApiModelProperty("创建时间")
    private Date createTime;
    /**
     * 更新时间
     */
    @ApiModelProperty("更新时间")
    private Date updateTime;

    public void init(Date currentTime) {
        this.updateTime = currentTime;
        this.lastNumber = 0L;
    }

    public String getOrgKey() {
        return getOrgId() + "_" + getTenantId() + "_" + getUniqueSegmentKey();
    }

}