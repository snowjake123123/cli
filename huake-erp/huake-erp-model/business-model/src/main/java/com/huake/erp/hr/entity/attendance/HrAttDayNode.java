package com.huake.erp.hr.entity.attendance;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.annotation.FieldStrategy;
import com.huake.erp.hr.typehandler.HrAttBusinessDateTypeHandler;
import com.huake.erp.hr.typehandler.HrAttLocalDateTimeTypeHandler;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;

/**
 * 员工业务日应打卡节点及当前结果。
 *
 * @author lwk
 * @since 2026-09-20
 */
@Getter
@Setter
@TableName(value = "hr_att_day_node", autoResultMap = true)
@ApiModel("员工业务日打卡节点")
public class HrAttDayNode implements Serializable {

    /**
     * 本轮同分钟合并已出现多基础来源，仅用于阻止后续合并重新填入错误归属。
     */
    @TableField(exist = false)
    @ApiModelProperty(hidden = true)
    private boolean ambiguousBasis;

    @Serial
    private static final long serialVersionUID = 1L;

    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @ApiModelProperty("主键ID")
    private Long id;

    @ApiModelProperty("组织用户ID")
    private Long userId;

    @ApiModelProperty("员工档案ID")
    private Long employeeId;

    @ApiModelProperty("业务日期")
    @TableField(typeHandler = HrAttBusinessDateTypeHandler.class)
    private Date attendanceDate;

    @ApiModelProperty(value = "节点顺序（由服务层按方向/场景派生，不落库）", hidden = true)
    @TableField(exist = false)
    private Integer seqNo;

    /**
     * 是否参与当前有效节点计划：0无效 1有效。无效节点保留身份且清空结果。
     */
    @ApiModelProperty(value = "节点是否有效：0无效 1有效", hidden = true)
    private Integer validFlag = 1;

    /**
     * 节点稳定业务键 N:{方向}:{yyyyMMddHHmm}，同一员工业务日内唯一。
     *
     * <p>仅用于差量同步与唯一约束，不返回前端、不替代 nodeId。
     * 在「节点合并完成后、事实匹配之前」生成：事实匹配中的弹性班平移会改写
     * scheduledTime，但不改 nodeKey，故键在多次重算间保持稳定。</p>
     */
    @ApiModelProperty(value = "节点稳定业务键（内部字段，不返回前端）", hidden = true)
    private String nodeKey;

/**
        * 原班次段序号，取值1至3，不是申请切分后的序号。
        *
        * <p>中途点可以带段号；多个来源不能唯一归属时为空。关联回班次配置时按本字段，
        * 不再用数据库序号反推（方案 5.2）。</p>
        */
    @ApiModelProperty(value = "原班次段序号1至3，不落库时用于内存关联", hidden = true)
    private Integer segmentNo;

    /**
     * 上下班配对序号，仅用于同一工作段内计算出勤分钟数。
     */
    @TableField(exist = false)
    @ApiModelProperty(value = "内存计算用工作时段配对序号", hidden = true)
    private Integer workPairNo;

    /**
     * 申请边界晚到或早走宽限分钟，合并节点取更严格阈值。
     */
    @TableField(exist = false)
    @ApiModelProperty(value = "申请边界晚到或早走宽限分钟，合并节点取更严格阈值", hidden = true)
    private Integer boundaryToleranceMinutes;

    /**
     * 申请边界异常达到缺卡的分钟阈值。
     */
    @TableField(exist = false)
    @ApiModelProperty(value = "申请边界异常达到缺卡的分钟阈值", hidden = true)
    private Integer boundaryAbsentMinutes;

    /**
     * 弹性平移前的计划时间，防止结算重复叠加偏移。
     */
    @TableField(exist = false)
    @ApiModelProperty(value = "弹性平移前的计划时间，防止结算重复叠加偏移", hidden = true)
    private Date baseScheduledTime;

    /**
     * 弹性平移前的窗口结束时间。
     */
    @TableField(exist = false)
    @ApiModelProperty(value = "弹性平移前的窗口结束时间", hidden = true)
    private Date baseWindowEnd;

    @ApiModelProperty("节点方向：1上班 2下班")
    private Integer nodeDirection;

    @ApiModelProperty("节点场景：1正常班次 2加班")
    private Integer nodeScene;

    @ApiModelProperty("节点来源")
    private Integer nodeSource;

    /**
     * 节点名称，由服务层按方向与场景派生，不落库。
     *
     * <p>方案 5.2：补卡、记录、统计、导出不再各自读已删除的 {@code node_name} 列，
     * 统一在节点组装工具按“普通场景按方向、加班场景生成加班上下班”转换，并复用国际化。</p>
     */
    @TableField(exist = false)
    @ApiModelProperty(value = "节点名称（服务层派生，不落库）", hidden = true)
    private String nodeName;

    /**
     * 原基础班次端点。
     *
     * <p>推移节点继承原端点；纯中途点、休息日与节假日加班点为空；
     * 合并后无法唯一归属时为空（方案 3.4）。不参与 {@code node_key}。</p>
     */
    @ApiModelProperty("原基础班次端点（内部字段，不返回前端）")
    @TableField(typeHandler = HrAttLocalDateTimeTypeHandler.class)
    private Date shiftScheduledTime;


    @ApiModelProperty("计划应打卡时间")
    @TableField(typeHandler = HrAttLocalDateTimeTypeHandler.class)
    private Date scheduledTime;

    @ApiModelProperty("实际打卡时间")
    @TableField(typeHandler = HrAttLocalDateTimeTypeHandler.class)
    private Date actualTime;

    /**
     * 考勤判定编码，豁免节点与待判定节点为空。
     */
    @ApiModelProperty("节点结果：1正常 2迟到 3严重迟到 4旷工迟到 5早退 6缺卡")
    private Integer nodeResult;

    @ApiModelProperty("结果证据类型：1管理员调整 2有效补卡 3有效原始打卡与申请覆盖 4缺卡推导")
    private Integer evidenceType;

    @ApiModelProperty("结果证据记录ID")
    private Long evidenceId;

    @ApiModelProperty("可打卡窗口开始时间")
    @TableField(typeHandler = HrAttLocalDateTimeTypeHandler.class)
    private Date windowStart;

    @ApiModelProperty("可打卡窗口结束时间")
    @TableField(typeHandler = HrAttLocalDateTimeTypeHandler.class)
    private Date windowEnd;

    @ApiModelProperty("是否豁免打卡：0否 1是")
    private Integer exemptFlag;

    @ApiModelProperty("豁免类型")
    private Integer exemptType;

    @ApiModelProperty("迟到分钟数")
    @TableField(insertStrategy = FieldStrategy.ALWAYS)
    private Integer lateMinutes;

    @ApiModelProperty("早退分钟数")
    @TableField(insertStrategy = FieldStrategy.ALWAYS)
    private Integer earlyMinutes;

    /**
     * 当前节点或人员日采用的考勤组版本主键，不是稳定组主档ID。
     */
    @ApiModelProperty("考勤组版本ID")
    private Long groupVersionId;

    @ApiModelProperty("结果来源：1原生 2钉钉 3久火模板")
    private Integer source;

    @ApiModelProperty(value = "创建时间", hidden = true)
    private Date createTime;

    @ApiModelProperty(value = "修改时间", hidden = true)
    private Date updateTime;

    @ApiModelProperty(value = "组织ID", hidden = true)
    private Long orgId;

    @ApiModelProperty(value = "租户ID", hidden = true)
    private Long tenantId;
}
