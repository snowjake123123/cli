package com.huake.erp.wecom.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.huake.erp.model.base.model.BaseModel;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.util.Date;

/**
 * ERP组织与企微组织绑定关系。
 *
 * @author sunxk
 * @since 2026-08-04
 */
@Getter
@Setter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@TableName("wecom_org_bind")
public class WecomOrgBind extends BaseModel {

    @Serial
    private static final long serialVersionUID = 1L;

    @TableId(value = "org_bind_id", type = IdType.ASSIGN_ID)
    /** 组织绑定主键。 */
    private Long orgBindId;
    /**
     * ERP组织ID。
     */
    private Long orgId;
    /**
     * 企微组织自建应用配置ID。
     */
    private Long corpAppId;
    /**
     * 冗余保存的CorpID，用于唯一性与审计。
     */
    private String corpId;
    /**
     * 绑定状态：0待激活、1已绑定、2连接异常、3已解绑。
     */
    private Integer bindStatus;
    /**
     * 绑定确认时间。
     */
    private Date bindTime;
    /**
     * 回调验证通过并激活的时间。
     */
    private Date activateTime;
    /**
     * 解绑时间。
     */
    private Date unbindTime;
    /**
     * 解绑原因。
     */
    private String unbindReason;
    /**
     * 最近一次全量同步成功时间。
     */
    private Date lastFullSyncTime;
    /**
     * 同步状态：0未同步、1同步中、2成功、3部分成功、4失败。
     */
    private Integer syncStatus;
}
