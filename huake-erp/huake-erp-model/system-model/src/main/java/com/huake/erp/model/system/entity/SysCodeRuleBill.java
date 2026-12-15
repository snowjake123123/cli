package com.huake.erp.model.system.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.huake.erp.model.base.model.BaseModel;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * 编码规则单据规则表实体类
 *
 * @author jiangzc
 * @since 2023-02-22
 */
@TableName(value = "sys_code_rule_bill")
@Getter
@Setter
@ToString
@ApiModel(value = "编码规则单据规则")
public class SysCodeRuleBill extends BaseModel {

    @Serial
    private static final long serialVersionUID = 5201746047874062771L;

    /**
     * 单据id
     */
    @TableId(value = "bill_id", type = IdType.ASSIGN_ID)
    @ApiModelProperty(value = "主键")
    private Long billId;

    /**
     * 模板id
     */
    @TableField(value = "module_id")
    @ApiModelProperty(value = "模板id")
    private Long moduleId;

    /**
     * 系统单据ID
     */
    @TableField(value = "sys_bill_id")
    @ApiModelProperty(value = "系统单据ID")
    private Long sysBillId;

    /**
     * 单据名称
     */
    @TableField(value = "bill_name")
    @ApiModelProperty(value = "单据名称")
    private String billName;

    /**
     * 单据名称
     */
    @TableField(value = "bill_key")
    @ApiModelProperty(value = "单据名称")
    private String billKey;

    @ApiModelProperty("所属单据编码")
    @TableField(exist = false)
    private String billCode;
    /**
     * 编码规则预览值
     */
    @TableField(value = "code_preview")
    @ApiModelProperty("编码规则预览值")
    private String codePreview;

    /**
     * 编码唯一key
     */
    @TableField(value = "code_unique_key")
    @ApiModelProperty("编码唯一key")
    private String codeUniqueKey;

    /**
     * 备注
     */
    @TableField(value = "remark")
    @ApiModelProperty(value = "备注")
    private String remark;

    /**
     * '0:启用，1禁用'
     */
    @TableField(value = "is_enabled")
    @ApiModelProperty(value = "'0:启用，1禁用'")
    private Integer isEnabled;

    /**
     * 是否预置
     */
    @TableField(value = "is_build_in")
    @ApiModelProperty(value = "是否预置")
    private Boolean isBuildIn;

    /**
     * 组织id
     */
    @TableField(value = "org_id")
    @ApiModelProperty(value = "组织id")
    private Long orgId;

    @ApiModelProperty("编码分段")
    @TableField(exist = false)
    private List<SysCodeRuleSegment> segmentList;

    /**
     * 获取编码分段时排序
     *
     * @return 排序后的编码分段
     */
    public List<SysCodeRuleSegment> getSortSegmentList() {
        if (segmentList != null && !segmentList.isEmpty()) {
            // 创建副本进行排序，避免ConcurrentModificationException
            List<SysCodeRuleSegment> sortedList = new ArrayList<>(segmentList);
            sortedList.sort(Comparator.comparingInt(SysCodeRuleSegment::getSegmentOrder));
            return sortedList;
        }
        return segmentList;
    }

}
