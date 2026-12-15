package com.huake.erp.hr.entity.attendance;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.huake.erp.hr.annotation.attendance.HrAttLogValue;
import com.huake.erp.model.base.annotation.EditBase;
import com.huake.erp.model.base.annotation.FieldName;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;
import java.math.BigDecimal;
import java.util.Date;

/**
 * 行政考勤加班规则。
 *
 * <p>单行就地更新：id 即加班规则身份ID，version_no 仅作为并发 CAS 防覆盖凭据（前端回传、
 * 保存时递增校验），不承担版本历史语义。全公司默认规则 is_default=1：适用范围不可改、
 * 不可删除、不可再建第二条。表无 delete_flag，自声明全部字段。</p>
 *
 * @author lwk
 * @since 2026-09-08
 */
@Getter
@Setter
@TableName("hr_att_overtime_rule")
@ApiModel("行政考勤加班规则")
public class HrAttOvertimeRule implements EditBase, Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @ApiModelProperty("主键ID")
    private Long id;

    @Override
    public Long getMId() {
        return this.id;
    }

    // ---------- 业务字段（参与操作日志 diff） ----------

    @FieldName("规则名称")
    @ApiModelProperty("规则名称，1~30字，组织内唯一")
    private String ruleName;

    @FieldName("负责人")
    @ApiModelProperty("负责人用户ID，仅维护与接收异常通知")
    private Long ownerUserId;

    @FieldName("最大跨天")
    @ApiModelProperty("开始日期与结束日期最多相差天数，0~31")
    private Integer maxSpanDays;

    @FieldName("最大跨时")
    @ApiModelProperty("开始时间与结束时间最多相差（小时），0.5~168，步长 0.5，默认 24")
    private BigDecimal maxSpanHours;

    @FieldName("最早提交类型")
    @HrAttLogValue(options = {"1=不限制", "2=最早需在加班开始前{0}天内"},
            relatedFields = {"applyEarliestDays"})
    @ApiModelProperty("可提交最早时间：1不限制 2最早需在加班开始前N天内")
    private Integer applyEarliestType;

    @ApiModelProperty("最早提交天数N，0~365")
    private Integer applyEarliestDays;

    @FieldName("最晚提交类型")
    @HrAttLogValue(options = {"1=不限制", "2=最晚需在开始前{0}天前", "3=最晚需在结束后{0}天内"},
            relatedFields = {"applyLatestDays"})
    @ApiModelProperty("可提交最晚时间：1不限制 2最晚需在开始前N天前 3最晚需在结束后N天内")
    private Integer applyLatestType;

    @ApiModelProperty("最晚提交天数N，0~365")
    private Integer applyLatestDays;

    // ---------- 版本与系统字段 ----------

    @ApiModelProperty("是否全公司默认规则：1是 2否；默认规则适用范围不可改且不可删除")
    private Integer isDefault;

    @ApiModelProperty("版本号，并发 CAS 防覆盖凭据（前端回传、保存时递增校验，非业务版本语义）")
    private Integer versionNo;

    // ---------- 审计与隔离 ----------

    @ApiModelProperty("创建人ID")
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
