package com.huake.erp.business.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

/**
 * 通知公告当前发布版本阅读统计响应。
 *
 * @author huake
 * @since 2026-09-01
 */
@Getter
@Setter
@ApiModel("通知公告阅读统计响应")
public class BizOaAnnouncementReadSummaryRespVo {

    @ApiModelProperty("已读人数")
    private Long readCount;

    @ApiModelProperty("未读人数")
    private Long unreadCount;
}
