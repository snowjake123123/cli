package com.huake.erp.wecom.vo.resp;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.util.Date;

/**
 * 企业微信SyncTaskRespVo。
 *
 * @author sunxk
 * @since 2026-08-04
 */
@Data
public class SyncTaskRespVo {
    /**
     * 同步任务ID。
     */
    @ApiModelProperty("同步任务ID")
    private Long syncTaskId;
    /**
     * 归属的ERP组织与企微组织绑定ID。
     */
    @ApiModelProperty("ERP组织与企微组织绑定ID")
    private Long orgBindId;
    /**
     * 任务类型：1首次全量、2人工全量、3定时增量、4回调增量、5离职资产同步。
     */
    @ApiModelProperty("任务类型：1首次全量、2人工全量、3定时增量、4回调增量、5离职资产同步")
    private Integer taskType;
    /**
     * 任务状态：0待执行、1执行中、2成功、3部分成功、4失败、5取消。
     */
    @ApiModelProperty("任务状态：0待执行、1执行中、2成功、3部分成功、4失败、5取消")
    private Integer taskStatus;
    /**
     * 待处理的数据总数。
     */
    @ApiModelProperty("待处理总数量")
    private Integer totalCount;
    /**
     * 已成功处理的数量。
     */
    @ApiModelProperty("成功数量")
    private Integer successCount;
    /**
     * 处理失败的数量。
     */
    @ApiModelProperty("失败数量")
    private Integer failCount;
    /**
     * 已执行的重试次数。
     */
    @ApiModelProperty("已重试次数")
    private Integer retryCount;
    /**
     * 最后一次错误码。
     */
    @ApiModelProperty("最后一次错误码")
    private String errorCode;
    /**
     * 最后一次错误说明。
     */
    @ApiModelProperty("最后一次错误描述")
    private String errorMessage;
    /**
     * 任务开始执行时间。
     */
    @ApiModelProperty("任务开始时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date startTime;
    /**
     * 任务结束执行时间。
     */
    @ApiModelProperty("任务结束时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date finishTime;
    /**
     * 任务创建时间。
     */
    @ApiModelProperty("创建时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date createTime;
}
