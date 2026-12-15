package com.huake.erp.fms.filing.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.huake.erp.model.base.model.BaseModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

/**
 * 备案预警规则。
 *
 * @author jiangzhongcheng
 * @since 2026-11-05
 */
@Getter
@Setter
@TableName("fms_tax_refund_filing_warn_rule")
public class FmsTaxRefundFilingWarnRule extends BaseModel {

    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @ApiModelProperty("主键ID")
    private Long id;

    @ApiModelProperty("组织ID")
    private Long orgId;

    @ApiModelProperty("逾期规则数值：退税后N")
    private Integer overdueValue;

    @ApiModelProperty("逾期规则单位：1日、2周、3月（FilingOverdueUnitEnum）")
    private Integer overdueUnit;

    @ApiModelProperty("预警时间点，逗号分隔（FilingWarnPointEnum）")
    private String warnPoints;

    @ApiModelProperty("自定义时间数值")
    private Integer customValue;

    @ApiModelProperty("自定义时间单位：1日、2周、3月")
    private Integer customUnit;

    /**
     * 触达对象不在本表,由关联表 fms_tax_refund_filing_warn_rule_remind 承载
     * （1:N,四类并存,WarnRemindTypeEnum 分型;名称不落库,回显/发送时按类型实时解析）。
     */

    @ApiModelProperty("乐观锁版本号")
    private Integer version;
}
