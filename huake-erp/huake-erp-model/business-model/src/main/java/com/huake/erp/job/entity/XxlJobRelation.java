package com.huake.erp.job.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

/**
 * xxl-job关联信息
 *
 * @author lwk
 * @date 2025/02/17
 */
@Data
@TableName(value = "xxl_job_relation")
@ApiModel(value = "xxl-job关联信息")
public class XxlJobRelation {

    /**
     * xxlJob关联主键id
     */
    @ApiModelProperty("主键id")
    @TableId
    private Long id;

    /**
     * xxlJob的id
     */
    @ApiModelProperty("xxlJob的id")
    private Integer jobId;

    /**
     * xxlJob的id
     */
    @ApiModelProperty("关联业务id")
    private Long relationId;
}
