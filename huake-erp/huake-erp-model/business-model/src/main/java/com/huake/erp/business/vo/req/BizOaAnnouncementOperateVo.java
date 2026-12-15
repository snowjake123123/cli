package com.huake.erp.business.vo.req;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.constraints.NotNull;
import java.io.Serial;
import java.io.Serializable;

/**
 * 公告操作入参（审核/置顶/取消置顶/作废等）
 *
 * @author huake
 * @since 2026-08-17
 */
@Getter
@Setter
@ToString
@ApiModel("公告操作入参")
public class BizOaAnnouncementOperateVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @NotNull(message = "{NotNull.BizOaAnnouncementOperateVo.announcementId}")
    @ApiModelProperty(value = "公告ID", required = true)
    private Long announcementId;

    @ApiModelProperty(value = "审核意见/备注(审核驳回时填写)")
    private String auditRemark;

    @ApiModelProperty(value = "置顶:true置顶 false取消置顶")
    private Boolean isPin;

    @ApiModelProperty(value = "置顶时间（置顶时由服务端记录）")
    @com.fasterxml.jackson.annotation.JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private java.util.Date pinTime;
}
