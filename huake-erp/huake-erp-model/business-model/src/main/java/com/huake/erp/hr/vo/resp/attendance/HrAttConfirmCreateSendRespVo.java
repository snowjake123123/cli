package com.huake.erp.hr.vo.resp.attendance;

import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.util.List;

/**
 * 创建并逐人发送的汇总结果。
 *
 * @author sunxk
 * @since 2026-10-14
 */
@Getter
@Setter
public class HrAttConfirmCreateSendRespVo {
    @ApiModelProperty("确认单ID")
    private Long confirmId;
    @ApiModelProperty("发送成功人数")
    private Integer successCount;
    @ApiModelProperty("发送失败人数")
    private Integer failedCount;
    @ApiModelProperty("逐人发送结果，含失败人员及原因；成功响应信封不代表所有人员均发送成功")
    private List<HrAttConfirmSendItemRespVo> employees;
}
