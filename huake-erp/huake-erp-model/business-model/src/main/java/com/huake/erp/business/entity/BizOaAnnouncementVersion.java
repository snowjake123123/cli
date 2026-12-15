package com.huake.erp.business.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.huake.erp.model.base.model.BaseModel;
import io.swagger.annotations.ApiModel;
import lombok.Getter;
import lombok.Setter;

import java.io.Serial;
import java.util.Date;

/**
 * 通知公告发布版本快照。
 *
 * @author huake
 * @since 2026-08-31
 */
@Getter
@Setter
@TableName("biz_oa_announcement_version")
@ApiModel("通知公告发布版本快照")
public class BizOaAnnouncementVersion extends BaseModel {
    @Serial
    private static final long serialVersionUID = 1L;

    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    private Long announcementId;
    private Integer publishVersion;
    private String title;
    private String content;
    private Integer scopeType;
    private String scopeDesc;
    private Integer publishType;
    private Date publishTime;
    private Date validStartTime;
    private Date expireTime;
    private Boolean isPin;
    private Date pinTime;
    private Boolean isReadConfirm;
    private String attachmentSnapshot;
}
