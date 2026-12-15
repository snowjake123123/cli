package com.huake.erp.fms.filing.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

/**
 * 退税备案库资料匹配进度响应（异步任务轮询，R-32/D-25）。
 *
 * @author jiangzhongcheng
 * @since 2026-11-05
 */
@Getter
@Setter
@ApiModel(value = "FilingMatchProgressRespVo", description = "退税备案库资料匹配进度响应")
public class FilingMatchProgressRespVo {

    @ApiModelProperty("匹配任务 ID")
    private String taskId;

    @ApiModelProperty("获取进度百分比，0-100")
    private Integer progress;

    @ApiModelProperty("同步新增附件数量")
    private Integer addedFileCount;

    @ApiModelProperty("移除的附件引用数量")
    private Integer removedFileCount;

    @ApiModelProperty("匹配失败的票数")
    private Integer failedBillCount;

    @ApiModelProperty("RUNNING、SUCCESS、PARTIAL_FAILED、FAILED")
    private String status;

    @ApiModelProperty("是否完成")
    private Boolean finished;

    @ApiModelProperty("结果说明文案，如「同步新增附件 12 份」")
    private String resultMsg;
}
