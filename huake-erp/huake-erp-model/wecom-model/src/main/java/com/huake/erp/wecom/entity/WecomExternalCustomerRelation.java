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
 * 企微外部联系人与ERP四类档案联系人关联。
 *
 * <p>关系记录保留历史状态；联系方式变化、联系人删除或重新匹配时仅将旧关系置为失效，
 * 不物理删除历史记录。</p>
 *
 * @author sunxk
 * @since 2026-08-04
 */
@Getter
@Setter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@TableName("wecom_external_customer_relation")
public class WecomExternalCustomerRelation extends BaseModel {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 关联记录主键。
     */
    @TableId(value = "relation_id", type = IdType.ASSIGN_ID)
    private Long relationId;
    /**
     * ERP组织与企微组织绑定ID。
     */
    private Long orgBindId;
    /**
     * 企微外部联系人镜像ID。
     */
    private Long externalCustomerId;
    /**
     * ERP档案类型：CUSTOMER、SUPPLIER、CARRIER、PROVIDER。
     */
    private String archiveType;
    /**
     * ERP档案主键。
     */
    private Long archiveId;
    /**
     * ERP档案联系人ID。
     */
    private Long archiveContactId;
    /**
     * 建立关系时命中的标准化手机号。
     */
    private String matchedMobile;
    /**
     * 档案编码快照。
     */
    private String archiveCode;
    /**
     * 档案名称快照。
     */
    private String archiveName;
    /**
     * 档案联系人名称快照。
     */
    private String archiveContactName;
    /**
     * 关联来源：1手机号自动匹配、2用户手工关联。
     */
    private Integer relationSource;
    /**
     * 是否主关联：0普通关联、1主关联。
     */
    private Integer primaryStatus;
    /**
     * 关系状态：1有效、2已失效。
     */
    private Integer relationStatus;
    /**
     * 建立匹配的时间。
     */
    private Date matchTime;
    /**
     * 执行手工关联的ERP用户ID；自动匹配时为系统用户。
     */
    private Long matchBy;
    /**
     * 关系失效时间。
     */
    private Date invalidTime;
    /**
     * 关系失效原因，不包含手机号等敏感数据。
     */
    private String invalidReason;
}
