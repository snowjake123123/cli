package com.huake.erp.hr.vo.resp.attendance;

import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.util.List;

/**
 * 创建确认单预览结果。
 *
 * @author sunxk
 * @since 2026-10-14
 */
@Getter
@Setter
public class HrAttConfirmPreviewRespVo {
    @ApiModelProperty("预览会话ID")
    private String previewId;
    @ApiModelProperty("预览数据版本")
    private String dataVersion;
    @ApiModelProperty("会话当前修订令牌；恢复系统底稿后为空，最终提交须原样传回")
    private String revisionToken;
    @ApiModelProperty("自动排除月份内无有效考勤记录后的人员总数，不受分页影响；全员排除时为0")
    private Integer employeeCount;
    @ApiModelProperty("排除无有效考勤记录后的完整人员摘要列表，由前端本地分页；全员排除时为空列表，逐日明细按人员单独查询")
    private List<HrAttConfirmPreviewEmployeeRespVo> employees;
}
