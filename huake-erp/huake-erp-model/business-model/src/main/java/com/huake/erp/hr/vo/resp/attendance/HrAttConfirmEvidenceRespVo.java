package com.huake.erp.hr.vo.resp.attendance;

import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

/**
 * 考勤确认凭证的声明与签名证据。
 *
 * @author sunxk
 * @since 2026-10-16
 */
@Getter
@Setter
public class HrAttConfirmEvidenceRespVo {
    @ApiModelProperty("确认声明；系统自动确认与员工点击确认使用不同声明")
    private String declaration;
    @ApiModelProperty("签名证据说明，系统自动确认不调取员工签名")
    private String signatureDescription;
    @ApiModelProperty("是否实际使用员工签名：0否 1是")
    private Integer signatureFlag;
    @ApiModelProperty("确认时留存的签名文件关联标识，不是密码学签名哈希")
    private String signatureVersion;
    @ApiModelProperty("确认时所用签名图片路径；未用签名或原文件不可用时为空")
    private String signaturePath;
    @ApiModelProperty("原签名文件MD5，用于文件核对，不是电子签名验签结果；文件不可用时为空")
    private String signatureFileMd5;
    @ApiModelProperty("发送快照数值摘要SHA-256，不是签名哈希")
    private String snapshotContentHash;
    @ApiModelProperty("该版本班次及实际打卡证据SHA-256，未留存时为空；不是签名哈希")
    private String snapshotEvidenceHash;
}
