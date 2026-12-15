package com.huake.erp.hr.vo.dto.attendance;

import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import java.util.Date;

/**
 * 正式考勤变化处理记录。
 *
 * @author sunxk
 * @since 2026-10-14
 */
@Getter
@Setter
public class HrAttConfirmChangeDto {
    @ApiModelProperty("变化记录ID")
    private Long id;
    @ApiModelProperty("人员确认单ID")
    private Long confirmEmployeeId;
    @ApiModelProperty("原发送快照ID")
    private Long oldSnapshotId;
    @ApiModelProperty("原内容哈希")
    private String oldContentHash;
    @ApiModelProperty("组织ID")
    private Long orgId;
    @ApiModelProperty("租户ID")
    private Long tenantId;
    @ApiModelProperty("处理状态")
    private Integer processStatus;
    @ApiModelProperty("失败原因")
    private String failReason;
    @ApiModelProperty("重试次数")
    private Integer retryCount;
    @ApiModelProperty("失败重试到期时间，领取后再次校验以防重复扫描绕过退避")
    private Date nextRetryTime;
    @ApiModelProperty("变化发生时留存的触发来源说明")
    private String triggerSource;
}
