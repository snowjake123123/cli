package com.huake.erp.model.system.entity.buildin;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import javax.validation.constraints.NotEmpty;
import java.util.Date;
import java.util.List;

/**
 * 预置编码规则
 *
 * @author xiaokang
 * @since 2025-06-13
 */
@Getter
@Setter
@TableName(value = "m_code_rule_bill")
public class MCodeRuleBill {

    @TableId
    private Long billId;

    /**
     * 模板id
     */
    private Long moduleId;

    /**
     * 系统单据ID
     */
    private Long sysBillId;

    /**
     * 单据名称
     */
    private String billName;

    /**
     * 单据名称
     */
    private String billKey;

    /**
     * 编码唯一key
     */
    private String codeUniqueKey;

    /**
     * 编码规则预览值
     */
    private String codePreview;

    /**
     * 备注
     */
    private String remark;

    /**
     * '0:启用，1禁用'
     */
    private Integer isEnabled;

    /**
     * 是否预置
     */
    private Boolean isBuildIn = true;

    private Integer deleteFlag;

    private Long createBy;

    private Date createTime;

    private Long updateBy;

    private Date updateTime;

    @ApiModelProperty("编码分段")
    @NotEmpty(message = "{NotEmpty.MCodeRuleBill.segmentList}")
    @TableField(exist = false)
    private List<MCodeRuleSegment> segmentList;
}
