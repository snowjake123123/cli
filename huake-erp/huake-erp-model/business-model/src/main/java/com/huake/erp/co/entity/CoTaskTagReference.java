package com.huake.erp.co.entity;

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
 * 任务标签关联类
 *
 * @author lw
 * @since 2024-07-04 17:05:33
 */
@Setter
@Getter
@ToString(callSuper = true)
@TableName(value = "co_task_tag_reference")
@ApiModel(value = "CoTaskTagReference", description = "任务标签关联类")
public class CoTaskTagReference implements Serializable {

    @Serial
    private static final long serialVersionUID = 575559287318158189L;

    /**
     * 主键id
     */
    @ApiModelProperty("主键id")
    @TableId
    private Long id;

    /**
     * 标签id
     */
    @ApiModelProperty("标签id")
    private Long tagId;
    /**
     * 任务id
     */
    @ApiModelProperty("任务id")
    private Long taskId;

    /**
     * 组织id
     */
    @ApiModelProperty("组织id")
    private Long orgId;

    /**
     * 租户id
     */
    @ApiModelProperty("租户id")
    private Long tenantId;

}


