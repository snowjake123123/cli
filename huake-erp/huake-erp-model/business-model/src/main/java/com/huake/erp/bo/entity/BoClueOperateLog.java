package com.huake.erp.bo.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;
import lombok.experimental.Accessors;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;

/**
 * @Author: rex
 * @Description: 线索日志表 Entity
 * @Date: 2025-03-05
 */
@ApiModel("线索日志表 Entity")
@Setter
@Getter
@ToString(callSuper = true)
@TableName("bo_clue_operate_log")
@Accessors(chain = true)
public class BoClueOperateLog implements Serializable {

    @Serial
    private static final long serialVersionUID = 9092337712746439590L;

    /**
     * 记录id
     */
    @TableId
    @ApiModelProperty(name = "id", value = "记录id")
    private Long id;

    /**
     * 线索id
     */
    @ApiModelProperty(name = "clueId", value = "线索id")
    private Long clueId;

    /**
     * 操作类型
     */
    @ApiModelProperty(name = "operateType", value = "操作类型")
    private Integer operateType;

    /**
     * 操作内容
     */
    @ApiModelProperty(name = "operateContent", value = "操作内容")
    private String operateContent;

    /**
     * 字段名称
     */
    @ApiModelProperty(name = "fieldName", value = "字段名称")
    private String fieldName;

    /**
     * 修改前值
     */
    @ApiModelProperty(name = "beforeEdit", value = "修改前值")
    private String beforeEdit;

    /**
     * 修改后值
     */
    @ApiModelProperty(name = "afterEdit", value = "修改后值")
    private String afterEdit;

    /**
     * 操作人id
     */
    @ApiModelProperty(name = "operateBy", value = "操作人id")
    private Long operateBy;

    /**
     * 操作人
     */
    @ApiModelProperty(name = "operateName", value = "操作人")
    private String operateName;

    @ApiModelProperty(value = "创建时间")
    private Date createTime;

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
