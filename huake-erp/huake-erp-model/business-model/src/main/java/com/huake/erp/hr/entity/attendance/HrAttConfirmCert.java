package com.huake.erp.hr.entity.attendance;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;

/**
 * 考勤确认凭证。
 *
 * @author sunxk
 * @since 2026-10-13
 */
@Getter
@Setter
@TableName("hr_att_confirm_cert")
public class HrAttConfirmCert implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;
    @ApiModelProperty("生成凭证时按系统配置编码规则生成的持久化编号")
    private String certNo;
    @ApiModelProperty("确认时历史签名文件路径，不使用员工最新签名")
    private String signaturePath;
    @ApiModelProperty("确认时历史签名文件摘要")
    private String signatureMd5;
    @ApiModelProperty("签名版本保存时间")
    private Date signatureSavedTime;
    @ApiModelProperty("失效触发信息快照，含操作人或来源业务及单号")
    private String invalidSource;
    @ApiModelProperty("撤回类型：1管理员手工 2系统自动；历史未留存为空")
    private Integer withdrawType;
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @ApiModelProperty("主键ID")
    private Long id;
    @ApiModelProperty("确认单ID（hr_att_confirm.id）")
    private Long confirmId;
    @ApiModelProperty("人员确认单ID（hr_att_confirm_employee.id）")
    private Long confirmEmployeeId;
    @ApiModelProperty("确认内容快照ID（hr_att_confirm_snapshot.id），凭证展示与快照完全一致")
    private Long snapshotId;
    @ApiModelProperty("组织用户ID（业务主体锚点）")
    private Long userId;
    @ApiModelProperty("员工档案ID（可能为空）")
    private Long employeeId;
    @ApiModelProperty("员工工号快照")
    private String employeeNo;
    @ApiModelProperty("员工姓名快照")
    private String employeeName;
    @ApiModelProperty("部门ID快照（主部门）")
    private Long deptId;
    @ApiModelProperty("部门名称快照")
    private String deptName;
    @ApiModelProperty("考勤月份，格式 YYYY-MM")
    private String statMonth;
    @ApiModelProperty("发送次数，与人员确认单的该次发送一一对应")
    private Integer sendTimes;
    @ApiModelProperty("确认方式：1员工点击确认 2系统自动确认；系统自动确认固定显示不调取用户签名")
    private Integer confirmType;
    @ApiModelProperty("是否调取用户签名：0否 1是")
    private Integer signatureFlag;
    @ApiModelProperty("签名版本快照，员工后续更新个人签名不修改既有凭证；签名图片走 sys_file_related")
    private String signatureVersion;
    @ApiModelProperty("该发送版本的计划自动确认时间，员工提前点击确认仍保留；未开启自动确认为空")
    private Date planAutoConfirmTime;
    @ApiModelProperty("实际确认时间")
    private Date confirmTime;
    @ApiModelProperty("凭证状态：1有效 2已失效；撤回后原凭证失效但可查")
    private Integer certStatus;
    @ApiModelProperty("失效原因")
    private String invalidReason;
    @ApiModelProperty("失效操作人ID，系统自动撤回为空")
    private Long invalidBy;
    @ApiModelProperty("失效时间")
    private Date invalidTime;
    @ApiModelProperty("创建人ID，员工自行确认为空")
    private Long createBy;
    @ApiModelProperty("创建时间")
    private Date createTime;
    @ApiModelProperty("修改人ID")
    private Long updateBy;
    @ApiModelProperty("修改时间")
    private Date updateTime;
    @ApiModelProperty("组织ID")
    private Long orgId;
    @ApiModelProperty("租户ID")
    private Long tenantId;
}
