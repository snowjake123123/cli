package com.huake.erp.user.vo.req;

import com.baomidou.mybatisplus.annotation.FieldStrategy;
import com.baomidou.mybatisplus.annotation.TableField;
import com.huake.erp.model.base.annotation.EditCode;
import com.huake.erp.model.base.annotation.EditModel;
import com.huake.erp.model.base.annotation.FieldName;
import com.huake.erp.model.base.enums.PlateNameEnum;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serializable;
import java.util.List;

/**
 * 公章管理
 *
 * @author kimi
 * @since 2025-08-04
 **/
@Setter
@Getter
@ToString
@ApiModel(value = "SysOrganizationSealVo", description = "公章管理入参")
@EditModel
public class SysOrganizationSealVo implements Serializable {
    private static final long serialVersionUID = 1L;
    /**
     * 组织ID
     */
    @ApiModelProperty("组织ID")
    private Long orgId;
    @EditCode
    @ApiModelProperty("组织编号")
    @FieldName(value = "组织编号", plateName = PlateNameEnum.BASE)
    private String orgCode;

    /**
     * 公章地址
     */
    @ApiModelProperty("公章,100 合同专用章， 101 公章, 173财务专用章")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private Long officialSealRelatedId;
    /**
     * 合同专用章
     */
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    @ApiModelProperty("合同专用章,100 合同专用章， 101 公章, 173财务专用章")
    private Long contractualOfficialSealRelatedId;
    /**
     * 财务专用章
     */
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    @ApiModelProperty("财务专用章,100 合同专用章， 101 公章, 173财务专用章")
    private Long financialSealRelatedId;
    /**
     * 公章地址
     */
    @ApiModelProperty("公章")
    private String officialSeal;
    /**
     * 合同专用章
     */
    @ApiModelProperty("合同专用章")
    private String contractualOfficialSeal;
    /**
     * 财务专用章
     */
    @ApiModelProperty("财务专用章")
    private String financialSeal;

    @ApiModelProperty("自定义章一")
    private String customSeal1;
    
    @ApiModelProperty("自定义章二")
    private String customSeal2;
    
    @ApiModelProperty("自定义章三")
    private String customSeal3;

    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    @ApiModelProperty("自定义章一")
    private Long customSeal1RelatedId;
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    @ApiModelProperty("自定义章二")
    private Long customSeal2RelatedId;
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    @ApiModelProperty("自定义章三")
    private Long customSeal3RelatedId;

    @ApiModelProperty("文件信息")
    private List<BizFileReqVo> fileReq;
}
