package com.huake.erp.business.vo.resp;

import com.huake.erp.model.base.vo.KeywordVo;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

/**
 * 公告已读记录列表查询入参
 *
 * @author huake
 * @since 2026-08-17
 */
@Getter
@Setter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@ApiModel("公告已读记录列表查询入参")
public class BizOaAnnouncementReadListVo extends KeywordVo {

    @ApiModelProperty(value = "公告ID", required = true)
    private Long announcementId;

    @ApiModelProperty(value = "发布版本号(不传默认当前版本；传历史版本可查看旧发布版本阅读明细，用于审计追溯)")
    private Integer publishVersion;

    @ApiModelProperty(value = "接收人关键字(姓名)")
    private String keyword;

    @ApiModelProperty(value = "阅读状态:0未读 1已读")
    private Boolean readFlag;

    @ApiModelProperty(value = "确认状态:0未确认 1已确认")
    private Boolean confirmFlag;
}
