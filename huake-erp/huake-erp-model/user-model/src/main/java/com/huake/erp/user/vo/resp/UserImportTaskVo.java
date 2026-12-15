package com.huake.erp.user.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

/**
 * 从租户导入用户-异步任务进度
 *
 * @author kimi
 * @since 2024-10-24
 */
@Getter
@Setter
@ToString
@ApiModel(value = "UserImportTaskVo", description = "从租户导入用户-异步任务进度")
public class UserImportTaskVo implements Serializable {

    @Serial
    private static final long serialVersionUID = -488890519263246520L;

    @ApiModelProperty("任务ID")
    private String taskId;

    @ApiModelProperty("任务状态 PENDING-排队中 RUNNING-进行中 SUCCESS-完成 FAILED-失败")
    private String status;

    @ApiModelProperty("总数")
    private Integer total = 0;

    @ApiModelProperty("已处理数量")
    private Integer processed = 0;

    @ApiModelProperty("成功数量")
    private Integer successCount = 0;

    @ApiModelProperty("失败数量")
    private Integer failCount = 0;

    @ApiModelProperty("进度百分比 0-100")
    private Integer progress = 0;

    @ApiModelProperty("失败列表")
    private List<UserImportFromTenantRespVo.UserImportFailVo> failList = new ArrayList<>();

    @ApiModelProperty("开始时间")
    private Date startTime;

    @ApiModelProperty("结束时间")
    private Date endTime;

    @ApiModelProperty("任务异常信息")
    private String errorMsg;

    public void incSuccess() {
        this.successCount++;
        this.processed++;
        this.failCount = this.processed - this.successCount;
        this.progress = this.total == 0 ? 100 : (int) Math.floor(this.processed * 100.0 / this.total);
    }

    public void incFail() {
        this.processed++;
        this.failCount = this.processed - this.successCount;
        this.progress = this.total == 0 ? 100 : (int) Math.floor(this.processed * 100.0 / this.total);
    }

    public void finish() {
        this.endTime = new Date();
        this.progress = 100;
        this.processed = this.total;
        this.status = this.failCount == 0 ? "SUCCESS" : (this.successCount == 0 ? "FAILED" : "SUCCESS");
    }
}
