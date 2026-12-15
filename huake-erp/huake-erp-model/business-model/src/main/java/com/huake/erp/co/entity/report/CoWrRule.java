package com.huake.erp.co.entity.report;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.annotation.Version;
import com.huake.erp.model.base.model.BaseModel;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serial;

/**
 * 工作报告中心-规则主表
 *
 * @author 苗朝府
 * @since 2026-10-20
 */
@TableName("co_wr_rule")
@ApiModel(value = "CoWrRule对象", description = "工作报告中心-规则主表")
@Setter
@Getter
public class CoWrRule extends BaseModel {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 规则ID
     */
    @TableId(value = "rule_id", type = IdType.ASSIGN_ID)
    @ApiModelProperty("规则ID")
    private Long ruleId;

    /**
     * 组织ID
     */
    @ApiModelProperty("组织ID")
    private Long orgId;

    /**
     * 规则名称（≤50；同一报告类型内唯一）
     */
    @ApiModelProperty("规则名称")
    private String ruleName;

    /**
     * 报告类型：1日报 2周报 3月报 4季度复盘 5年度述职
     */
    @ApiModelProperty("报告类型 1日报 2周报 3月报 4季度复盘 5年度述职")
    private Integer reportType;

    /**
     * 提交截止偏移天数：-30~30（负数=周期结束前 N 天，0=当日）
     */
    @ApiModelProperty("提交截止偏移天数 -30~30")
    private Integer deadlineOffsetDays;

    /**
     * 提交截止时分：HH:mm
     */
    @ApiModelProperty("提交截止时分 HH:mm")
    private String deadlineTime;

    /**
     * 自动归档天数：0~90，留空=不自动归档（触发基准=审阅完成时点 + N 天）
     */
    @ApiModelProperty("自动归档天数 0~90，留空=不自动归档")
    private Integer autoArchiveDays;

    /**
     * 提交方式：1在线填写 2文件上传，可多选（逗号分隔）
     */
    @ApiModelProperty("提交方式 1在线填写 2文件上传，可多选")
    private String submitModes;

    /**
     * 允许主文件格式：DOC,DOCX,PPT,PPTX,PDF,MD（逗号分隔）
     */
    @ApiModelProperty("允许主文件格式")
    private String allowFileTypes;

    /**
     * 主文件大小上限（MB）
     */
    @ApiModelProperty("主文件大小上限(MB)")
    private Integer primaryFileMaxMb;

    /**
     * 附加附件单文件上限（MB），数量不限
     */
    @ApiModelProperty("附加附件单文件上限(MB)")
    private Integer attachMaxMb;

    /**
     * 绑定审批流程模型ID（项目方案规则专用）
     */
    @ApiModelProperty("绑定审批流程模型ID")
    private Long flowModelId;

    /**
     * 绑定审批流程名称
     */
    @ApiModelProperty("绑定审批流程名称")
    private String flowModelName;

    /**
     * 提醒节点：24H,2H,30M,DEADLINE,OVERDUE（逗号分隔）
     */
    @ApiModelProperty("提醒节点")
    private String remindNodes;

    /**
     * 逾期提醒间隔（小时）
     */
    @ApiModelProperty("逾期提醒间隔(小时)")
    private Integer overdueIntervalHours;

    /**
     * 逾期提醒最大次数
     */
    @ApiModelProperty("逾期提醒最大次数")
    private Integer overdueMaxTimes;

    /**
     * 状态：0停用 1启用
     */
    @ApiModelProperty("状态 0停用 1启用")
    private Integer status;

    /**
     * 规则版本，每次修改 +1
     */
    @ApiModelProperty("规则版本")
    private Integer ruleVersion;

    /**
     * 乐观锁版本
     */
    @Version
    @ApiModelProperty("乐观锁版本")
    private Integer version;

    /**
     * 创建人姓名（规则设置数据权限锚定创建人）
     */
    @TableField("create_name")
    @ApiModelProperty("创建人姓名")
    private String createName;
}
