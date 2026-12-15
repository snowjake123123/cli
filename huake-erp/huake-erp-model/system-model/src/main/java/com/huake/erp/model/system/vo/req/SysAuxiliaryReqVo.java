package com.huake.erp.model.system.vo.req;

import com.huake.erp.model.base.vo.PageVO;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.constraints.NotBlank;
import java.util.List;

/**
 * 辅助资料筛选条件
 *
 * @author kimi
 * @since 2022-12-20
 */
@Setter
@Getter
@ToString
@EqualsAndHashCode(callSuper = true)
@ApiModel(value = "SysAuxiliaryReqVo", description = "辅助资料-筛选条件")
public class SysAuxiliaryReqVo extends PageVO {
    private static final long serialVersionUID = -3049829644630824285L;

    /**
     * 辅助资料类型
     */
    @ApiModelProperty("辅助资料类型")
    @NotBlank(message = "{NotBlank.SysAuxiliaryReqVo.auxiliaryType}")
    private String auxiliaryType;

    /**
     * 附件类型分组
     * 如果无特殊说明，则调取附件类型下拉菜单时传值，0报价用途1采购用途2生产用途4销售用途5其他用途
     * 特殊说明：
     * 1. 费用类型分组取单据枚举 BizSourceBillTypeEnum
     */
    @ApiModelProperty("附件类型分组，非必填")
    private Integer useGroup;
    /**
     * 跟进方式
     */
    @ApiModelProperty("跟进方式 字典取值follow_up_type")
    private List<Integer> followUp;
    /**
     * 所属组织id
     */
    @ApiModelProperty("所属组织id，可以不填")
    private Long orgId;
    /**
     * 启用禁用状态
     */
    @ApiModelProperty("启用禁用状态")
    private Integer status;
    /**
     * 是否系统内置
     */
    @ApiModelProperty("是否系统内置")
    private Boolean isBuildIn;
    private Long tenantId;
}

