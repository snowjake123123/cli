package com.huake.erp.hr.entity;
import com.baomidou.mybatisplus.annotation.FieldStrategy;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.huake.erp.model.base.model.BaseModel;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import java.util.Date;

/**
 * @author jiangzc
 * @since 2026-05-18
 */
@Data
@TableName("hr_employee_onboard_base")
@ApiModel(value = "HrEmployeeOnboardBase对象", description = "入职申请表")
public class HrEmployeeOnboardBase extends BaseModel {

    @TableId(type = IdType.ASSIGN_ID)
    @ApiModelProperty("主键ID")
    private Long id;

    @TableField("onboard_code")
    @ApiModelProperty("入职单据编号")
    private String onboardCode;

    @TableField("bill_date")
    @ApiModelProperty("单据日期")
    private Date billDate;

    @TableField("onboard_status")
    @ApiModelProperty("入职状态：待入职、已入职、已取消")
    private Integer onboardStatus;

    @TableField("flow_status")
    @ApiModelProperty("审核状态")
    private Integer flowStatus;

    /**
     * 最近一次成功提交时间，重新提交时更新。
     */
    @TableField("submit_time")
    @ApiModelProperty("最近一次成功提交时间")
    private Date submitTime;

    /**
     * 本次入职审批新建的员工档案，复职时关联本次档案而非历史离职档案。
     */
    @TableField("employee_id")
    @ApiModelProperty("本次入职关联的员工档案id")
    private Long employeeId;

    /**
     * 本次入职审批通过并完成档案处理的时间，作为面谈生成基准，不随档案编辑变化。
     */
    @TableField("talk_trigger_time")
    @ApiModelProperty("入职面谈触发时间")
    private Date talkTriggerTime;

    @TableField("instance_id")
    @ApiModelProperty("审核流程id")
    private Long instanceId;

    @TableField("employee_name")
    @ApiModelProperty("员工姓名")
    private String employeeName;

    @TableField("phone")
    @ApiModelProperty("联系电话")
    private String phone;

    @TableField("personal_email")
    @ApiModelProperty("联系邮箱")
    private String personalEmail;

    @TableField("id_type")
    @ApiModelProperty("证件类型：1-居民身份证、2-港澳台通行证、3-外国人永久居留证、4-军官证/士兵证、5-驾驶证、6-其他")
    private Integer idType;

    @TableField("id_no")
    @ApiModelProperty("证件号码")
    private String idNo;

    @TableField(value = "dept_id", updateStrategy = FieldStrategy.ALWAYS)
    @ApiModelProperty("部门id")
    private Long deptId;

    @TableField(value = "dept_name", updateStrategy = FieldStrategy.ALWAYS)
    @ApiModelProperty("部门名称")
    private String deptName;

    @TableField(value = "post_id", updateStrategy = FieldStrategy.ALWAYS)
    @ApiModelProperty("岗位id")
    private Long postId;

    @TableField(value = "post_name", updateStrategy = FieldStrategy.ALWAYS)
    @ApiModelProperty("岗位名称")
    private String postName;

    @TableField("onboard_time")
    @ApiModelProperty("入职时间")
    private Date onboardTime;

    @TableField(value = "remark", updateStrategy = FieldStrategy.ALWAYS)
    @ApiModelProperty("入职备注")
    private String remark;

    @TableField("cancel_reason_type")
    @ApiModelProperty("取消原因类型：0 企业取消、1 个人取消")
    private Integer cancelReasonType;

    @TableField("cancel_detail")
    @ApiModelProperty("取消详细原因")
    private String cancelDetail;

    @TableField("org_id")
    @ApiModelProperty("组织id")
    private Long orgId;

    @ApiModelProperty("创建人姓名")
    private String createName;

}
