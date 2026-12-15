package com.huake.erp.model.system.entity.buildin;


import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import com.huake.erp.model.base.model.BaseModel;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

/**
 * 辅助资料-通用表(MAuxiliary)实体类
 *
 * @author kimi
 * @since 2023-07-28
 */
@Setter
@Getter
@ToString(callSuper = true)
@TableName(value = "m_auxiliary")
@ApiModel(value = "MAuxiliary", description = "辅助资料-内置表-实体类")
public class MAuxiliary extends BaseModel {
    private static final long serialVersionUID = -98300769979559657L;
    /**
     * id
     */
    @ApiModelProperty("id")
    private Long id;
    /**
     * 编码
     */
    @ApiModelProperty("编码标识")
    private String contactTypeCode;
    /**
     * 中文名称
     */
    @ApiModelProperty("中文名称")
    private String cnName;
    private Integer sort;
    /**
     * 英文名称
     */
    @ApiModelProperty("英文名称")
    private String enName;
    /**
     * 来源名称
     */
    @ApiModelProperty("来源名称")
    private String sourceName;
    /**
     * 来源方式
     */
    @ApiModelProperty("来源方式")
    private String sourceWay;
    /**
     * 来源方式
     */
    @ApiModelProperty("来源类别")
    private String sourceCategory;
    /**
     * 附件的用途分组 字典取值
     */
    @ApiModelProperty("附件的用途分组 字典取值")
    private String useGroup;
    /**
     * 辅助资料类型
     */
    @ApiModelProperty("辅助资料类型")
    private String auxiliaryType;
    /**
     * 启用禁用状态
     */
    @ApiModelProperty("启用禁用状态")
    private Integer status;
    /**
     * 跟进方式
     */
    @ApiModelProperty("跟进方式 字典取值follow_up_type")
    private String followUp;
    /**
     * 是否内置
     */
    @ApiModelProperty("是否内置")
    private Boolean isBuildIn = true;
    /**
     * 适用渠道（仅广告资源类型使用）：all=全部；其他为客户来源 id，逗号分隔
     */
    @ApiModelProperty("适用渠道（仅广告资源类型使用）：all=全部；其他为客户来源 id，逗号分隔")
    private String applicableChannels;

    @ApiModelProperty(value = "租户id", hidden = true)
    @TableField(exist = false)
    private Long tenantId;
}

