package com.huake.erp.business.vo.resp;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.util.Date;

/**
 * 通知公告阅读明细响应。
 *
 * @author huake
 * @since 2026-08-31
 */
@Getter
@Setter
@ApiModel("通知公告阅读明细响应")
public class BizOaAnnouncementReadRespVo {

    @ApiModelProperty("接收人用户ID")
    private Long userId;

    @ApiModelProperty("接收人姓名快照")
    private String realName;

    @ApiModelProperty("发布版本号")
    private Integer publishVersion;

    @ApiModelProperty("是否已读")
    private Boolean readFlag;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    @ApiModelProperty("首次打开时间")
    private Date firstReadTime;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    @ApiModelProperty("最后打开时间")
    private Date readTime;

    @ApiModelProperty("是否已确认已知晓")
    private Boolean confirmFlag;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    @ApiModelProperty("确认时间")
    private Date confirmTime;

    @ApiModelProperty("接收人快照命中来源")
    private String sourceType;

    @ApiModelProperty("用户头像")
    private String userAvatar;
}
