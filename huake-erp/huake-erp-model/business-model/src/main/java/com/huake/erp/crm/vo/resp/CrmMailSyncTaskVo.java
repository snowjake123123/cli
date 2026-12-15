package com.huake.erp.crm.vo.resp;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;

/**
 * 客户列表同步邮件任务信息
 *
 * @author mcf
 * @date 2026/12/04
 */
@Getter
@Setter
@ToString
@ApiModel(value = "CrmMailSyncTaskVo", description = "客户列表同步邮件任务信息")
public class CrmMailSyncTaskVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 7317654471729462029L;

    @ApiModelProperty("任务id")
    private String taskId;

    @ApiModelProperty("列表场景：private 私海客户列表，open 公海客户列表")
    private String scene;

    @ApiModelProperty("同步范围：all 全部客户，selected 已勾选客户")
    private String scope;

    @ApiModelProperty("任务状态：RUNNING 执行中，SUCCESS 执行成功，FAILED 执行失败")
    private String status;

    @ApiModelProperty("命中客户总数")
    private Integer totalCustomers = 0;

    @ApiModelProperty("已处理客户数")
    private Integer processedCustomers = 0;

    @ApiModelProperty("新增邮件关联数")
    private Integer inserted = 0;

    @ApiModelProperty("已存在跳过的邮件关联数")
    private Integer skipped = 0;

    @ApiModelProperty("处理失败的邮件关联数")
    private Integer failed = 0;

    @ApiModelProperty("预估完成时长（分钟）")
    private Integer estimatedMinutes = 1;

    @ApiModelProperty("任务开始时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date startTime;

    @ApiModelProperty("任务结束时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date endTime;

    @ApiModelProperty("结果提示")
    private String message;
}
