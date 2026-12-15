package com.huake.erp.flashnote.vo.req;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.io.Serializable;

/**
 * AI 云记列表查询
 *
 * @author 苗朝府
 * @since 2026-11-12
 */
@Data
@ApiModel("AI 云记列表查询")
public class FlashNotePageReq implements Serializable {
    private static final long serialVersionUID = 1L;

    @ApiModelProperty("页码")
    private Integer pageNum = 1;

    @ApiModelProperty("每页条数（最多 100）")
    private Integer pageSize = 10;

    @ApiModelProperty("关键字：标题、记录人、纪要主题和摘要")
    private String keyword;

    @ApiModelProperty("处理状态：PENDING 处理中 / SUMMARIZED 已完成 / FAILED 失败")
    private String status;

    @ApiModelProperty("归档状态：UNLINKED 待归档 / LINKED 已归档")
    private String relateState;

    @ApiModelProperty("录音时所在的业务")
    private String contextType;

    @ApiModelProperty("开始日期 yyyy-MM-dd")
    private String beginDate;

    @ApiModelProperty("结束日期 yyyy-MM-dd")
    private String endDate;

    @ApiModelProperty("只看我记录的")
    private Boolean onlyMine = Boolean.FALSE;

    @ApiModelProperty("只看我能修改的（能关联到业务的）：业务详情里「添加关联」挑云记用")
    private Boolean editableOnly = Boolean.FALSE;

    @ApiModelProperty("排除处理失败记录：PC 列表默认将失败记录收纳到顶部异常条时传 true，保证主列表分页条数准确")
    private Boolean excludeFailed = Boolean.FALSE;
}
