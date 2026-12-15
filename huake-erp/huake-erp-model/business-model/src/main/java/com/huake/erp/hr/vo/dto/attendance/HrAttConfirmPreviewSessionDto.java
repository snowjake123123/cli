package com.huake.erp.hr.vo.dto.attendance;

import com.huake.erp.hr.vo.req.attendance.HrAttConfirmCreateReqVo;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

/**
 * 创建确认单的短期预览会话。
 *
 * @author sunxk
 * @since 2026-10-14
 */
@Getter
@Setter
public class HrAttConfirmPreviewSessionDto {
    @ApiModelProperty("租户ID")
    private Long tenantId;
    @ApiModelProperty("组织ID")
    private Long orgId;
    @ApiModelProperty("操作者ID")
    private Long operatorId;
    @ApiModelProperty("正式数据及完整人员范围版本")
    private String dataVersion;
    @ApiModelProperty("完整确认范围及创建请求")
    private HrAttConfirmCreateReqVo request;
    @ApiModelProperty("当前有效修订令牌；恢复系统底稿后为空")
    private String revisionToken;
    @ApiModelProperty("预览绝对过期时间，毫秒；导入及恢复不延长有效期")
    private Long expiresAt;
}
