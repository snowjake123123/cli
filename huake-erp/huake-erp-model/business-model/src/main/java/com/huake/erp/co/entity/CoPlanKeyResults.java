package com.huake.erp.co.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;
import java.util.Objects;

/**
 * 计划关键结果表
 *
 * @author zhangfan
 * @since 2024-03-27
 */
@Data
@TableName("co_plan_key_results")
@ApiModel(value = "CoPlanKeyResults对象", description = "计划关键结果表")
public class CoPlanKeyResults implements Serializable {

    @Serial
    private static final long serialVersionUID = -5308275633223067436L;

    /**
     * 计划关键结果id
     */
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @ApiModelProperty("计划关键结果id")
    private Long id;

    /**
     * 计划id
     */
    @ApiModelProperty("计划id")
    private Long planId;

    /**
     * 关键结果内容
     */
    @ApiModelProperty("关键结果内容")
    private String keyResultsContent;

    /**
     * 关键结果权重
     */
    @ApiModelProperty("关键结果权重")
    private Integer weight;

    /**
     * 关键结果目标进度
     */
    @ApiModelProperty("关键结果目标进度")
    private Integer targetProgress;

    /**
     * 创建时间
     */
    @ApiModelProperty("创建时间")
    @TableField(fill = FieldFill.INSERT)
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date createTime;

    /**
     * 创建人
     */
    @ApiModelProperty("创建人")
    @TableField(fill = FieldFill.INSERT)
    private Long createBy;

    /**
     * 租户id
     */
    @ApiModelProperty("租户id")
    @TableField(fill = FieldFill.INSERT)
    private Long tenantId;

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (o == null || getClass() != o.getClass()) {
            return false;
        }
        CoPlanKeyResults coPlanKeyResults = (CoPlanKeyResults) o;
        return id.equals(coPlanKeyResults.id)
                && planId.equals(coPlanKeyResults.planId)
                && Objects.equals(keyResultsContent, coPlanKeyResults.keyResultsContent)
                && Objects.equals(weight, coPlanKeyResults.weight)
                && Objects.equals(targetProgress, coPlanKeyResults.targetProgress)
                && Objects.equals(createTime, coPlanKeyResults.createTime)
                && createBy.equals(coPlanKeyResults.createBy);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id, planId, keyResultsContent, weight, targetProgress, createTime, createBy);
    }

}
