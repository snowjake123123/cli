package com.huake.erp.hr.vo.resp.attendance;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.util.Date;

/**
 * 员工端考勤确认详情，复用快照指标并补充当前版本操作信息。
 *
 * @author sunxk
 * @since 2026-10-15
 */
@Getter
@Setter
public class HrAttConfirmAppDetailRespVo extends HrAttConfirmSnapshotRespVo {
    @ApiModelProperty("确认单ID")
    private Long confirmId;
    @ApiModelProperty("本页操作预期发送快照ID；撤回或员工确认时与expectedSendTimes一起原样回传，不得重新查询后替换")
    private Long expectedSnapshotId;
    @ApiModelProperty("本页操作预期发送次数；撤回或员工确认时原样回传")
    private Integer expectedSendTimes;
    @ApiModelProperty("发送状态：2已发送 3已撤回")
    private Integer sendStatus;
    @ApiModelProperty("发送状态名称，已国际化")
    private String sendStatusName;
    @ApiModelProperty("确认状态：1未确认 2已确认；撤回后保留原确认状态")
    private Integer confirmStatus;
    @ApiModelProperty("确认状态名称，已国际化")
    private String confirmStatusName;
    @ApiModelProperty("当前版本实际发送时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm", timezone = "GMT+8")
    private Date sendTime;
    @ApiModelProperty("实际确认时间，未确认时为空")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm", timezone = "GMT+8")
    private Date confirmTime;
    @ApiModelProperty("自动撤回状态：1无需处理 2处理中 3已完成 4处理失败；处理中或失败不可确认")
    private Integer autoWithdrawStatus;
    @ApiModelProperty("是否允许发起确认：当前版本已发送、未确认且自动撤回状态为1；缺签名时引导维护签名，提交时仍需校验")
    private Boolean canConfirm;
    @ApiModelProperty("员工确认是否调取本人已保存签名：0否 1是")
    private Integer signatureFlag;
    @ApiModelProperty("本人是否已保存可用签名；仅当前可确认且要求签名时检查，其他情况为空")
    private Boolean signatureReady;
    @ApiModelProperty("签名图片路径：待确认且要求签名时为本人当前可用签名，已确认时为当前发送版本凭证留存的签名；无签名或自动确认为空")
    private String signaturePath;
    @ApiModelProperty("个人签名区域说明，已国际化；本页不提供签名画板")
    private String signatureDescription;
}
