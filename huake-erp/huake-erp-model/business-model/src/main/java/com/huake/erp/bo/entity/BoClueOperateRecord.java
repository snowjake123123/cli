package com.huake.erp.bo.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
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
import lombok.experimental.Accessors;

import java.io.Serial;
import java.io.Serializable;

/**
 * @Author: rex
 * @Description: 线索分配表 Entity
 * @Date: 2025-03-05
 */
@ApiModel("线索分配表 Entity")
@Setter
@Getter
@EqualsAndHashCode(callSuper = true)
@ToString(callSuper = true)
@TableName("bo_clue_operate_record")
@Accessors(chain = true)
public class BoClueOperateRecord extends BaseModel implements Serializable {

    @Serial
    private static final long serialVersionUID = -2276788879534066910L;

    /**
     * 主键分配信息id
     */
    @TableId
    @ApiModelProperty(name = "id", value = "主键分配信息id")
    private Long id;

    /**
     * 线索数据id
     */
    @ApiModelProperty(name = "clueId", value = "线索数据id")
    private Long clueId;

    /**
     * 商机线索类型：1私海 2公海
     */
    @ApiModelProperty(name = "clueType", value = "商机线索类型：1私海 2公海")
    private Integer clueType;

    /**
     * 类型：1分配 2领取 3 释放
     */
    @ApiModelProperty(name = "operateType", value = "类型：1分配 2领取 3 释放")
    private Integer operateType;

    /**
     * 操作人ID(接收人、领取人、原所属人)
     */
    @ApiModelProperty(name = "operateby", value = "操作人ID(接收人、领取人、原所属人)")
    private Long operateBy;

    /**
     * 操作人名称
     */
    @ApiModelProperty(name = "operateName", value = "操作人名称")
    private String operateName;

    /**
     * 原所属人ID
     */
    @ApiModelProperty(name = "originalOwnerBy", value = "原所属人ID")
    private Long originalOwnerBy;

    /**
     * 原所属人名称
     */
    @ApiModelProperty(name = "originalOwnerName", value = "原所属人名称")
    private String originalOwnerName;

    /**
     * 释放原因
     */
    @ApiModelProperty(name = "releaseReason", value = "释放原因")
    private String releaseReason;

    /**
     * 组织id
     */
    @ApiModelProperty(name = "orgId", value = "组织id")
    @TableField(fill = FieldFill.INSERT)
    private Long orgId;
}
