package com.huake.erp.hr.entity.attendance;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.annotation.TableField;
import com.huake.erp.hr.typehandler.HrAttBusinessDateTypeHandler;
import com.huake.erp.hr.annotation.attendance.HrAttLogValue;
import com.huake.erp.model.base.annotation.EditBase;
import com.huake.erp.model.base.annotation.FieldName;
import com.huake.erp.model.base.enums.FieldTypeEnum;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;
import java.util.Date;

/**
 * 行政考勤节假日。
 *
 * <p>单行就地更新：id 即实体身份ID；version_no 仅作并发 CAS 凭据（前端打开回显、保存回传，
 * 防并发覆盖，非业务版本语义）；每次保存直接更新该行，不生成版本行。
 * 来源：1法定生成（仅启停）2手动新建（可增删改）。
 * 表无 delete_flag，故自声明全部字段不继承 BaseModel。</p>
 *
 * @author lwk
 * @since 2026-09-07
 */
@Getter
@Setter
@TableName(value = "hr_att_holiday", autoResultMap = true)
@ApiModel("行政考勤节假日")
public class HrAttHoliday implements EditBase, Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @ApiModelProperty("主键ID")
    private Long id;

    @Override
    public Long getMId() {
        return this.id;
    }

    // ---------- 业务字段（参与操作日志 diff） ----------

    @FieldName("节日名称")
    @ApiModelProperty("节日名称，1~30字，同年度内不重名")
    private String holidayName;

    @FieldName("年份")
    @ApiModelProperty("所属年份，按开始日期归属")
    private Integer year;

    @FieldName(value = "来源", type = FieldTypeEnum.KEY_VALUE_PAIR)
    @HrAttLogValue(options = {"1=法定生成", "2=手动新建"})
    @ApiModelProperty("来源：1法定生成 2手动新建")
    private Integer source;

    @FieldName(value = "状态", type = FieldTypeEnum.KEY_VALUE_PAIR)
    @HrAttLogValue(options = {"0=启用", "1=停用"})
    @ApiModelProperty("状态：0启用 1停用（EnableDisableEnum）")
    private Integer status;

    @FieldName("开始日期")
    @ApiModelProperty("连续假期第一天")
    @TableField(typeHandler = HrAttBusinessDateTypeHandler.class)
    private Date startDate;

    @FieldName("结束日期")
    @ApiModelProperty("连续假期最后一天，最长30天")
    @TableField(typeHandler = HrAttBusinessDateTypeHandler.class)
    private Date endDate;

    @FieldName("说明")
    @ApiModelProperty("说明，0~500字")
    private String remark;

    // ---------- 版本与系统字段（不参与 diff） ----------

    @ApiModelProperty("版本号，并发 CAS 防覆盖凭据（前端回传、保存时递增校验，非业务版本语义）")
    private Integer versionNo;

    // ---------- 审计与隔离 ----------

    @ApiModelProperty("创建人ID，系统生成为空展示系统")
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
