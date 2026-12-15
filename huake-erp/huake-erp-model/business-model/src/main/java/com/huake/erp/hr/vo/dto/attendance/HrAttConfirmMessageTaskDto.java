package com.huake.erp.hr.vo.dto.attendance;

import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

/**
 * 确认通知分渠道持久化任务及领取凭据。
 *
 * @author sunxk
 * @since 2026-11-26
 */
@Getter
@Setter
public class HrAttConfirmMessageTaskDto {
    @ApiModelProperty("任务ID")
    private Long id;
    @ApiModelProperty("本次通知批次ID，重复提醒生成新批次")
    private Long batchId;
    @ApiModelProperty("人员确认单ID")
    private Long confirmEmployeeId;
    @ApiModelProperty("发送快照ID")
    private Long snapshotId;
    @ApiModelProperty("渠道：1电脑弹窗 2手机推送")
    private Integer channel;
    @ApiModelProperty("任务状态：1待处理 2投递中 3成功 4失败 5失效")
    private Integer status;
    @ApiModelProperty("失败次数，20次后转人工")
    private Integer retryCount;
    @ApiModelProperty("本次领取标识，防止过期消费者覆盖新结果")
    private String claimToken;
    @ApiModelProperty("已渲染消息载荷，两渠道复用同一站内消息")
    private String payload;
    @ApiModelProperty("组织ID")
    private Long orgId;
    @ApiModelProperty("租户ID")
    private Long tenantId;
}
