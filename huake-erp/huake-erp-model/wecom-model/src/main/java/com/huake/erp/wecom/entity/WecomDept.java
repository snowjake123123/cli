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
 * 企微部门镜像。
 *
 * @author sunxk
 * @since 2026-08-04
 */
@Getter
@Setter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@TableName("wecom_dept")
public class WecomDept extends BaseModel {

    @Serial
    private static final long serialVersionUID = 1L;

    @TableId(value = "dept_id", type = IdType.ASSIGN_ID)
    /** 部门镜像记录主键。 */
    private Long deptId;
    /**
     * 企微组织自建应用配置ID。
     */
    private Long corpAppId;
    /**
     * 企业微信部门ID，不等同于本表主键。
     */
    private Long wecomDeptId;
    /**
     * 企业微信父部门ID。
     */
    private Long parentWecomDeptId;
    /**
     * 部门名称。
     */
    private String deptName;
    /**
     * 部门英文名称。
     */
    private String deptNameEn;
    /**
     * 部门排序号。
     */
    private Integer deptOrder;
    /**
     * 部门状态：0正常、1已删除或不可见。
     */
    private Integer deptStatus;
    /**
     * 企业微信原始数据快照JSON。
     */
    private String rawData;
    /**
     * 最近一次同步时间。
     */
    private Date lastSyncTime;
    /**
     * 最近一次全量同步中看到该部门的任务ID。
     */
    private Long lastSeenTaskId;
}
