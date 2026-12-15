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
 * 企微内部员工与部门关系。
 *
 * @author sunxk
 * @since 2026-08-04
 */
@Getter
@Setter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@TableName("wecom_internal_user_dept")
public class WecomInternalUserDept extends BaseModel {

    @Serial
    private static final long serialVersionUID = 1L;

    @TableId(value = "internal_user_dept_id", type = IdType.ASSIGN_ID)
    /** 关系记录主键。 */
    private Long internalUserDeptId;
    /**
     * 企微内部员工ID。
     */
    private Long internalUserId;
    /**
     * 部门镜像记录ID（wecom_dept.dept_id）。
     */
    private Long wecomDeptId;
    /**
     * 是否部门负责人：0否、1是。
     */
    private Integer isLeader;
    /**
     * 员工在部门内的排序。
     */
    private Integer deptOrder;
}
