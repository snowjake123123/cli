package com.huake.erp.business.entity;


import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;

/**
 * 业务单据状态变更记录实体类
 *
 * @author kimi
 * @since 2023-02-13
 */
@Setter
@Getter
@ToString(callSuper = true)
@TableName(value = "biz_order_change_record")
@ApiModel(value = "BizOrderChangeRecord", description = "业务单据状态变更记录-实体类")
@AllArgsConstructor
@NoArgsConstructor
public class BizOrderChangeRecord implements Serializable {


    @Serial
    private static final long serialVersionUID = 921466766511900403L;
    /**
     * 记录id
     */
    @ApiModelProperty("记录id")
    @TableId
    private Long id;
    /**
     * 单据id
     */
    @ApiModelProperty("单据id")
    private Long dataId;
    /**
     * 单据编号
     */
    @ApiModelProperty("单据编号")
    private String dataCode;
    /**
     * 单据类型
     */
    @ApiModelProperty("单据类型")
    private Integer sourceType;
    /**
     * 操作类型枚举值
     */
    @ApiModelProperty("操作类型枚举值")
    private Integer operateEnum;
    /**
     * 操作类型
     */
    @ApiModelProperty("操作类型")
    private String operateType;
    /**
     * 字段名称
     */
    @ApiModelProperty("字段名称")
    private String fieldName;
    /**
     * 变更状态
     */
    @ApiModelProperty("变更状态")
    private String orderStatus;
    /**
     * 变更说明
     */
    @ApiModelProperty("变更说明")
    private String changeDescription;
    /**
     * 操作id
     */
    @ApiModelProperty("操作id")
    private Long operateBy;
    /**
     * 操作号码：工号或编码，产品要求先放工号
     */
    @ApiModelProperty("操作号码：工号或编码，产品要求先放工号")
    private String operateAccount;
    /**
     * 操作人
     */
    @ApiModelProperty("操作人")
    private String operateName;
    /**
     * 操作时间
     */
    @ApiModelProperty("操作时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date operateTime;
    /**
     * 组织id
     */
    @ApiModelProperty("组织id")
    private Long orgId;
    /**
     * 租户id
     */
    @ApiModelProperty("租户id")
    private Long tenantId;
    /**
     * 单据编号是否可跳转
     */
    @ApiModelProperty("单据编号是否可跳转")
    @TableField(exist = false)
    private Boolean jumpable;

    public BizOrderChangeRecord(Long dataId, String dataCode) {
        this.dataId = dataId;
        this.dataCode = dataCode;
    }
}

