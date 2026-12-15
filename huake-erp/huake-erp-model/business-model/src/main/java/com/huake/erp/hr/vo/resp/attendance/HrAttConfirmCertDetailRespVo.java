package com.huake.erp.hr.vo.resp.attendance;

import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

/**
 * 管理端凭证与其固定发送快照。
 *
 * @author sunxk
 * @since 2026-10-14
 */
@Getter
@Setter
public class HrAttConfirmCertDetailRespVo {
    @ApiModelProperty("凭证")
    private HrAttConfirmCertRespVo cert;
    @ApiModelProperty("该发送版本内容快照")
    private HrAttConfirmSnapshotRespVo snapshot;
    @ApiModelProperty("该发送版本的导入修订摘要，不包含其他人员或后续版本的修订")
    private HrAttConfirmRevisionSummaryRespVo revisionSummary;
    @ApiModelProperty("确认声明及确认时留存的签名证据")
    private HrAttConfirmEvidenceRespVo evidence;
}
