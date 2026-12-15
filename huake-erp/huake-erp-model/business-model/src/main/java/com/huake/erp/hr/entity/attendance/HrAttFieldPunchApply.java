package com.huake.erp.hr.entity.attendance;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Getter;
import lombok.Setter;

import java.util.Date;

/** 外勤打卡审批单，主键与对应打卡事实共用。 */
@Getter
@Setter
@TableName("hr_att_field_punch_apply")
public class HrAttFieldPunchApply {

    @TableId(value = "punch_event_id", type = IdType.INPUT)
    private Long punchEventId;
    private String billCode;
    /** 提交时节点上已计入考勤、待本单通过后替换的打卡事实。 */
    private Long replacedEventId;
    private Integer approvalStatus;
    private Long instanceId;
    private Long createBy;
    private Date createTime;
    private Long updateBy;
    private Date updateTime;
    private Long orgId;
    private Long tenantId;
}
