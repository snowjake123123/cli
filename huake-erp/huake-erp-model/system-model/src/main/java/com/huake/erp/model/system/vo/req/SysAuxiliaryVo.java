package com.huake.erp.model.system.vo.req;

import com.huake.erp.model.base.validation.AuxAttachmentTypeGroup;
import com.huake.erp.model.base.validation.AuxCommonGroup;
import com.huake.erp.model.base.validation.AuxSourceGroup;
import com.huake.erp.model.base.validation.UpdateGroup;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import javax.validation.constraints.Size;

/**
 * 辅助资料-(SysAuxiliaryVo)更新基类
 *
 * @author kimi
 * @since 2022-12-20
 */
@Setter
@Getter
@ToString(callSuper = true)
@ApiModel(value = "SysAuxiliaryV2Vo", description = "辅助资料-更新基类")
public class SysAuxiliaryVo {
    /**
     * id
     */
    @ApiModelProperty("id，新增不传，修改必填")
    @NotNull(groups = {UpdateGroup.class}, message = "{NotNull.SysAuxiliaryVo.id}")
    private Long id;
    /**
     * 编码
     */
    @ApiModelProperty("编码标识")
    private String contactTypeCode;
    /**
     * 中文名称
     */
    @ApiModelProperty("中文名称,不需要可不传")
    @NotBlank(groups = {AuxCommonGroup.class}, message = "{NotBlank.SysAuxiliaryVo.cnName}")
    @Size(message = "{Size.SysAuxiliaryVo.cnName}", max = 100)
    private String cnName;
    /**
     * 英文名称
     */
    @ApiModelProperty("英文名称")
    @Size(message = "{Size.SysAuxiliaryVo.enName}", max = 100)
    private String enName;
    /**
     * 辅助资料类型
     */
    @ApiModelProperty("辅助资料类型")
    @NotBlank(message = "{NotBlank.SysAuxiliaryVo.auxiliaryType}")
    private String auxiliaryType;
    /**
     * 附件的用途分组 字典取值
     */
    @ApiModelProperty("附件的用途分组 字典取值")
    @NotBlank(groups = {AuxAttachmentTypeGroup.class}, message = "{NotBlank.SysAuxiliaryVo.useGroup}")
    private String useGroup;
    /**
     * 跟进方式
     */
    @ApiModelProperty("跟进方式 字典取值follow_up_type")
    private String followUp;
    /**
     * 来源名称
     */
    @ApiModelProperty("来源名称，客户来源新增修改必填")
    @NotBlank(groups = {AuxSourceGroup.class}, message = "{NotBlank.SysAuxiliaryVo.sourceName}")
    @Size(message = "{Size.SysAuxiliaryVo.sourceName}", max = 100)
    private String sourceName;
    /**
     * 来源方式
     */
    @ApiModelProperty("来源方式，客户来源新增修改必填")
    @NotBlank(groups = {AuxSourceGroup.class}, message = "{NotBlank.SysAuxiliaryVo.sourceWay}")
    @Size(message = "{Size.SysAuxiliaryVo.sourceWay}", max = 100)
    private String sourceWay;
    /**
     * 来源方式
     */
    @ApiModelProperty("来源类别")
    @NotBlank(groups = {AuxSourceGroup.class}, message = "{NotBlank.SysAuxiliaryVo.sourceCategory}")
    @Size(message = "{Size.SysAuxiliaryVo.sourceCategory}", max = 100)
    private String sourceCategory;
    /**
     * 适用渠道（仅广告资源类型使用）：all=全部；其他为客户来源 id，逗号分隔
     * 必填性由 Service 校验（仅 AdResourceType 强制；其他类型允许为空）
     */
    @ApiModelProperty("适用渠道（仅广告资源类型使用）：all=全部；其他为客户来源 id，逗号分隔")
    @Size(message = "{Size.SysAuxiliaryVo.applicableChannels}", max = 500)
    private String applicableChannels;
}

