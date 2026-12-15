package com.huake.erp.hr.vo.resp.attendance;

import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.util.List;

/**
 * 底稿导入差异预览。
 *
 * @author sunxk
 * @since 2026-10-14
 */
@Getter
@Setter
public class HrAttConfirmRevisionPreviewRespVo {
    @ApiModelProperty("修订令牌")
    private String revisionToken;
    @ApiModelProperty("修订后的完整预览摘要，含同一previewId、dataVersion及全部人员，供前端分页刷新")
    private HrAttConfirmPreviewRespVo preview;
    @ApiModelProperty("差异明细")
    private List<HrAttConfirmRevisionItemRespVo> changes;
}
