package com.huake.erp.user.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;

/**
 * 试用申请表(SysTrialApply)实体类
 *
 * @author lwk
 * @since 2025-08-23 17:15:43
 */
@Setter
@Getter
@ToString(callSuper = true)
@TableName(value = "sys_trial_apply")
@ApiModel(value = "SysTrialApply", description = "试用申请表-实体类")
public class SysTrialApply implements Serializable {

    @Serial
    private static final long serialVersionUID = -2644915815785477803L;
    /**
     * 主键id
     */
    @ApiModelProperty("主键id")
    @TableId
    private Long id;
    /**
     * 企业名称
     */
    @ApiModelProperty("企业名称")
    private String companyName;
    /**
     * 员工数量
     *
     * @see com.huake.erp.user.enums.EmployeesNumEnum
     */
    @ApiModelProperty("员工数量 1：1~10，2：10~30，3：30~50，4：50以上")
    private Integer employeesNum;
    /**
     * 姓名
     */
    @ApiModelProperty("姓名")
    private String name;
    /**
     * 性别0:男，1:女，2未知
     */
    @ApiModelProperty("性别0:男，1:女，2未知")
    private Integer sex;
    /**
     * 职位
     */
    @ApiModelProperty("职位")
    private String post;

    /**
     * 电话
     */
    @ApiModelProperty("电话")
    private String phone;
    /**
     * 邮箱
     */
    @ApiModelProperty("邮箱")
    private String email;
    /**
     * 申请版本（1:基础版、8:专业版、2:企业版、3:旗舰版）
     *
     * @see com.huake.erp.model.base.enums.PvEnum
     */
    @ApiModelProperty("申请版本（1:基础版、8:专业版、2:企业版、3:旗舰版）")
    private Long pvId;

    /**
     * 审核状态（1：待审核，2：拒绝，3同意）
     *
     * @see com.huake.erp.user.enums.ApplyAuditStatusEnum
     */
    @ApiModelProperty("审核状态（1：待审核，2：拒绝，3同意）")
    private Integer auditStatus;
    /**
     * 申请时间
     */
    @ApiModelProperty("申请时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date createTime;

    /**
     * 试用时长
     */
    @ApiModelProperty("试用时长")
    private Integer duration;
    /**
     * 到期时间
     */
    @ApiModelProperty("到期时间")
    private Date expirationTime;

    @ApiModelProperty("试用用户ID")
    private Long userId;

    /**
     * 过期状态0:未过期 1:已过期
     */
    @ApiModelProperty("过期状态0:未过期 1:已过期")
    private Boolean expirationStatus;

    @ApiModelProperty("删除标志 0未刪除 1已刪除")
    private Integer deleteFlag;
}
