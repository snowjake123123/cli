package com.huake.erp.crm.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.huake.erp.model.base.model.BaseModel;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;

import java.io.Serial;
import java.util.Date;

/**
 * 重复客户冲突组(crm_duplicate_group)
 *
 * @author lwk
 * @since 2026-03-04
 */
@Getter
@Setter
@EqualsAndHashCode(callSuper = true)
@TableName("crm_duplicate_group")
@ApiModel(value = "CrmDuplicateGroup", description = "重复客户冲突组")
public class CrmDuplicateGroup extends BaseModel {

    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty("冲突组ID")
    @TableId(value = "group_id", type = IdType.ASSIGN_ID)
    private Long groupId;

    @ApiModelProperty("冲突字段中文名称")
    private String duplicateFieldZn;

    @ApiModelProperty("冲突字段英文名称")
    private String duplicateFieldEn;

    @ApiModelProperty("冲突字段code")
    private String duplicateCode;

    @ApiModelProperty("冲突值")
    private String duplicateValue;

    @ApiModelProperty("组内客户数")
    private Integer customerCount;

    @ApiModelProperty("风险等级：0=普通(=2), 1=中风险(=3), 2=高风险(>=4)")
    private Integer riskLevel;

    @ApiModelProperty("发现时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date foundTime;

    @ApiModelProperty("处理状态：0=待处理, 1=已忽略")
    private Integer processStatus;

    @ApiModelProperty("组织ID")
    private Long orgId;

    /**
     * 根据客户数量计算风险等级
     */
    public static Integer calcRiskLevel(int customerCount) {
        if (customerCount >= 4) {
            return 2;
        } else if (customerCount == 3) {
            return 1;
        } else {
            return 0;
        }
    }
}
