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

/**
 * 企微组织功能配置。
 *
 * <p>配置按ERP组织与企微组织绑定保存。离职自动禁用未配置时按开启处理，
 * 客户分管人同步未配置时按关闭处理。</p>
 *
 * @author sunxk
 * @since 2026-08-04
 */
@Getter
@Setter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@TableName("wecom_org_config")
public class WecomOrgConfig extends BaseModel {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 配置主键。
     */
    @TableId(value = "org_config_id", type = IdType.ASSIGN_ID)
    private Long orgConfigId;
    /**
     * ERP组织与企微组织绑定ID。
     */
    private Long orgBindId;
    /**
     * 企微成员离职后是否自动禁用其已匹配的ERP用户：0关闭、1开启，未配置时按开启处理。
     */
    private Integer disableErpUserOnWecomExit;
    /**
     * 是否把企微客户跟进人追加为CUSTOMER主关联档案分管人：0关闭、1开启。
     */
    private Integer syncExternalFollowersToCustomerOwner;
}
