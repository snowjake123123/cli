package com.huake.erp.wms.vo.req;

import com.huake.erp.model.base.vo.PageVO;
import com.huake.erp.model.system.entity.SysScheduleRule;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import java.util.List;

/**
 * 库存预警规则请求VO
 *
 * @author system
 * @since 2023-04-03
 */
@Data
@ApiModel(value = "WmsInvWarningRuleReqVo对象", description = "库存预警规则请求VO")
public class WmsInvWarningRuleReqVo extends PageVO implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 主键ID
     */
    @ApiModelProperty(value = "主键ID")
    private Long id;

    /**
     * 预警规则名称（不可重复）
     */
    @ApiModelProperty(value = "预警规则名称（不可重复）", required = true)
    private String ruleName;

    /**
     * 预警仓库IDs（多个逗号分隔，空表示全量仓库）
     */
    @ApiModelProperty(value = "预警仓库IDs（多个逗号分隔，空表示全量仓库）")
    private String warningWarehouseIds;

    /**
     * 提醒方式：1-实时提示，2-定时提示
     */
    @ApiModelProperty(value = "提醒方式：1-实时提示，2-定时提示", required = true)
    private Integer remindType;

    /**
     * 通知人IDs（多个逗号分隔）
     */
    @ApiModelProperty(value = "通知人IDs（多个逗号分隔）", required = true)
    private String notifyUserIds;

    /**
     * 通知方式：1-邮件通知，2-消息通知，3-两者都有
     */
    @ApiModelProperty(value = "通知方式：1-邮件通知，2-消息通知", required = true)
    private String notifyWay;

    /**
     * 预警类型：1-库存预警，2-效期预警，3-呆滞库存预警
     */
    @ApiModelProperty(value = "预警类型：1-库存预警，2-效期预警，3-呆滞库存预警", required = true)
    private Integer warningType;

    /**
     * 预警级别：1-普通，2-警告，3-紧急
     */
    @ApiModelProperty(value = "预警级别：1-普通，2-警告，3-紧急", required = true)
    private Integer warningLevel;

    /**
     * 预警方式：1-库存百分比预警，2-库存阈值预警
     */
    @ApiModelProperty(value = "预警方式：1-库存百分比预警，2-库存阈值预警", required = true)
    private Integer warningMode;

    /**
     * 最大基准库存数（百分比预警用）
     */
    @ApiModelProperty(value = "最大基准库存数（百分比预警用）")
    private BigDecimal baseMaxStock;

    /**
     * 最大预警百分比（0-100，百分比预警用）
     */
    @ApiModelProperty(value = "最大预警百分比（0-100，百分比预警用）")
    private Integer maxWarningPercent;

    /**
     * 最小基准库存数（百分比预警用）
     */
    @ApiModelProperty(value = "最小基准库存数（百分比预警用）")
    private BigDecimal baseMinStock;

    /**
     * 最小预警百分比（0-100，百分比预警用）
     */
    @ApiModelProperty(value = "最小预警百分比（0-100，百分比预警用）")
    private Integer minWarningPercent;

    /**
     * 最大预警库存（阈值预警用）
     */
    @ApiModelProperty(value = "最大预警库存（阈值预警用）")
    private BigDecimal maxWarningStock;

    /**
     * 最小预警库存（阈值预警用）
     */
    @ApiModelProperty(value = "最小预警库存（阈值预警用）")
    private BigDecimal minWarningStock;

    /**
     * 是否启用：0-禁用，1-启用
     */
    @ApiModelProperty(value = "是否启用：0-禁用，1-启用", required = true)
    private Integer isEnable;

    /**
     * 备注
     */
    @ApiModelProperty(value = "备注")
    private String remark;

    /**
     * 组织id
     */
    @ApiModelProperty(value = "组织id")
    private Long orgId;

    /**
     * 租户ID
     */
    @ApiModelProperty(value = "租户ID")
    private Long tenantId;

    /**
     * 产品ID列表
     */
    @ApiModelProperty(value = "产品ID列表")
    private List<Long> pdIds;

    /**
     * 周期组件
     */
    @ApiModelProperty("周期组件")
    private SysScheduleRule scheduleRule;
}
