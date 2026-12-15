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
 * 企微离职客户继承接替人快照。
 *
 * @author sunxk
 * @since 2026-08-04
 */
@Getter
@Setter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@TableName("wecom_resignation_handover_successor")
public class WecomResignationHandoverSuccessor extends BaseModel {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 接替人记录主键。
     */
    @TableId(value = "successor_id", type = IdType.ASSIGN_ID)
    private Long successorId;
    /**
     * 离职继承任务ID。
     */
    private Long handoverTaskId;
    /**
     * 接替人企微员工镜像ID。
     */
    private Long takeoverInternalUserId;
    /**
     * 接替人企微UserID快照。
     */
    private String takeoverWecomUserId;
    /**
     * 接替人ERP用户ID快照。
     */
    private Long takeoverSysUserId;
    /**
     * 接替人姓名快照。
     */
    private String takeoverUserName;
}
