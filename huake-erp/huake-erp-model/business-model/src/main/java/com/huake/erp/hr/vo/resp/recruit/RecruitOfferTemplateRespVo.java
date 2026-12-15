package com.huake.erp.hr.vo.resp.recruit;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.huake.erp.model.base.validation.UpdateGroup;
import com.huake.erp.model.system.vo.req.BizFileReq;
import com.huake.erp.model.system.vo.resp.BizFileResp;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import java.io.Serial;
import java.util.Date;
import java.util.List;

/**
 * offer模板信息vo
 *
 * @author rex
 * @since 2025-02-27
 */
@Getter
@Setter
@ToString(callSuper = true)
@ApiModel(value = "EdmMailTemplateRespVo邮箱模板", description = "EDM邮箱模板详情")
public class RecruitOfferTemplateRespVo {

    @Serial
    private static final long serialVersionUID = 1493508498184436857L;

    @ApiModelProperty("文件信息")
    private List<BizFileResp> fileResp;

    @ApiModelProperty("文件信息 objType = 24")
    private BizFileReq fileReq;

    @ApiModelProperty("主键list")
    private List<Long> idList;

    @ApiModelProperty("模板id")
    @TableId
    @NotNull(groups = {UpdateGroup.class}, message = "{NotNull.RecruitOfferTemplateRespVo.templateId}")
    private Long templateId;

    @ApiModelProperty("模板名称")
    @NotBlank(message = "{NotBlank.RecruitOfferTemplateRespVo.templateName}")
    private String templateName;

    @ApiModelProperty("模板内容")
    @NotBlank(message = "{NotBlank.RecruitOfferTemplateRespVo.templateContent}")
    private String templateContent;

    @ApiModelProperty("所属组织id")
    private Long orgId;

    @ApiModelProperty(value = "逻辑删除标志", hidden = true)
    @TableField(fill = FieldFill.INSERT)
    @TableLogic
    private Integer deleteFlag;

    @ApiModelProperty(value = "租户id", hidden = true)
    @TableField(fill = FieldFill.INSERT)
    private Long tenantId;

    @ApiModelProperty(value = "创建人", hidden = true)
    @TableField(fill = FieldFill.INSERT)
    private Long createBy;

    @ApiModelProperty(value = "创建时间", hidden = true)
    @TableField(fill = FieldFill.INSERT)
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date createTime;

    @ApiModelProperty(value = "更新人", hidden = true)
    @TableField(fill = FieldFill.INSERT_UPDATE)
    private Long updateBy;

    @ApiModelProperty(value = "更新时间", hidden = true)
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    @TableField(fill = FieldFill.INSERT_UPDATE)
    private Date updateTime;

    /**
     * 创建人姓名
     */
    @ApiModelProperty("创建人姓名")
    @TableField(exist = false)
    private String createName;

}
