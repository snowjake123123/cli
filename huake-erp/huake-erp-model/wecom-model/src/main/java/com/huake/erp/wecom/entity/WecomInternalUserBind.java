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
 * 企微内部员工与ERP用户绑定关系。
 *
 * @author sunxk
 * @since 2026-08-04
 */
@Getter
@Setter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@TableName("wecom_internal_user_bind")
public class WecomInternalUserBind extends BaseModel {

    @Serial
    private static final long serialVersionUID = 1L;

    @TableId(value = "internal_user_bind_id", type = IdType.ASSIGN_ID)
    /** ERP用户绑定关系主键。 */
    private Long internalUserBindId;
    /**
     * ERP组织与企微组织绑定ID。
     */
    private Long orgBindId;
    /**
     * 企微内部员工ID。
     */
    private Long internalUserId;
    /**
     * 已绑定的ERP用户ID。
     */
    private Long sysUserId;
    /**
     * 已绑定的ERP账号ID。
     */
    private Long accountId;
    /**
     * 管理员手工匹配状态：0未匹配、1已匹配。
     */
    private Integer matchStatus;
    /**
     * 管理员完成手工匹配的时间。
     */
    private Date matchTime;
    /**
     * 执行手工匹配的ERP用户ID。
     */
    private Long matchBy;
    /**
     * 身份绑定状态：0未绑定、1已绑定、2已解绑。
     */
    private Integer bindStatus;
    /**
     * 员工完成企微扫码绑定时间。
     */
    private Date confirmTime;
}
