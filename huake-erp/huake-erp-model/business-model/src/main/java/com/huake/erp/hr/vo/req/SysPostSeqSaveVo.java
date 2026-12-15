package com.huake.erp.hr.vo.req;

import com.huake.erp.model.base.validation.UpdateGroup;
import com.huake.erp.user.annotation.HrModuleCode;
import com.huake.erp.user.annotation.HrModuleId;
import com.huake.erp.user.annotation.HrModuleName;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.Size;
import java.io.Serial;
import java.io.Serializable;

/**
 * 岗位序列保存 VO
 *
 * @author lwk
 * @since 2026-05-29
 */
@Getter
@Setter
@ToString
@ApiModel(value = "SysPostSeqSaveVo", description = "岗位序列保存参数")
public class SysPostSeqSaveVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @HrModuleId
    @ApiModelProperty("主键ID")
    private Long id;

    @HrModuleCode
    @ApiModelProperty("序列编码")
    @Size(max = 64, message = "{Size.SysPostSeqSaveVo.seqCode}", groups = UpdateGroup.class)
    private String seqCode;

    @HrModuleName
    @NotBlank(message = "{NotBlank.SysPostSeqSaveVo.seqName}")
    @Size(max = 20, message = "{Size.SysPostSeqSaveVo.seqName}")
    @ApiModelProperty("序列名称")
    private String seqName;

    @ApiModelProperty("上级序列ID，0表示顶级")
    private Long parentId;

    @ApiModelProperty("启用状态：0-启用，1-禁用")
    private Integer enable;

    @ApiModelProperty("排序值")
    private Integer sortOrder;

    @ApiModelProperty("所属组织ID")
    private Long orgId;
}
