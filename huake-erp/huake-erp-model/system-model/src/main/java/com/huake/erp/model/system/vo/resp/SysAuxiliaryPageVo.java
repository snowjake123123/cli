package com.huake.erp.model.system.vo.resp;

import com.huake.erp.model.base.vo.BaseVo;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.util.List;

/**
 * 辅助资料(SysAuxiliaryPageVo)详情页
 *
 * @author kimi
 * @since 2022-12-20
 */
@Setter
@Getter
@ToString
@EqualsAndHashCode(callSuper = true)
@ApiModel(value = "SysAuxiliaryPageVo", description = "辅助资料-详情页")
public class SysAuxiliaryPageVo extends BaseVo {
    @Serial
    private static final long serialVersionUID = -386372904089963426L;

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
    /**
     * 英文名称
     */
    @ApiModelProperty("英文名称")
    private String enName;
    /**
     * 附件的用途分组值
     */
    @ApiModelProperty(value = "附件的用途分组值", hidden = true)
    private String useGroup;
    /**
     * 附件的用途分组详情
     */
    @ApiModelProperty(value = "附件的用途分组详情")
    private List<String> useGroupList;
    /**
     * 跟进方式
     */
    @ApiModelProperty("跟进方式 字典取值follow_up_type")
    private String followUp;
    /**
     * 跟进方式
     */
    @ApiModelProperty("跟进方式名称")
    private String followUpName;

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
     * 辅助资料类型
     */
    @ApiModelProperty("辅助资料类型")
    private String auxiliaryType;
    /**
     * 适用渠道（仅广告资源类型使用）：all=全部；其他为客户来源 id，逗号分隔
     */
    @ApiModelProperty("适用渠道（仅广告资源类型使用）：all=全部；其他为客户来源 id，逗号分隔")
    private String applicableChannels;
    /**
     * 适用渠道展示名称列表（前端用），如 ['全部'] 或 ['1688262992938475521','谷歌推广']
     */
    @ApiModelProperty("适用渠道展示名称列表")
    private List<String> applicableChannelNames;
    /**
     * 所属组织id
     */
    @ApiModelProperty("所属组织id")
    private Long orgId;
    /**
     * 所属组织名称
     */
    @ApiModelProperty("所属组织名称")
    private String orgName;
    /**
     * 启用禁用状态
     */
    @ApiModelProperty("启用禁用状态")
    private Integer status;

    @ApiModelProperty("是否系统内置")
    private Boolean isBuildIn;
    private Integer sort;
}

