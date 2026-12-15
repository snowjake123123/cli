package com.huake.erp.bp.vo.req;

import com.baomidou.mybatisplus.annotation.TableField;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.constraints.NotEmpty;
import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * 服务商档案基础信息视图
 *
 * @author yuan.y
 * @version 1.0
 * @since 2023-02-04
 */
@Getter
@Setter
@ToString
@ApiModel("服务商档案基础信息视图")
public class BpDealingsArchivesBaseVo implements Serializable {

    @Serial
    private static final long serialVersionUID = -1596548635036005630L;

    @ApiModelProperty("服务商编码")
    private String dealingsCode;

    @TableField("dealings_id")
    private Long dealingsId;

    @ApiModelProperty("服务商名称")
    private String dealingsName;

    @ApiModelProperty("服务商简称")
    private String dealingsShortName;

    @ApiModelProperty("分管人id")
    @NotEmpty(message = "{NotEmpty.BpDealingsArchivesBaseVo.chargeUserIds}")
    private List<Long> chargeUserIds;

    @ApiModelProperty("承运商分类id")
    @NotEmpty(message = "{NotEmpty.BpDealingsArchivesBaseVo.categoryIds}")
    private List<Long> categoryIds;

    @ApiModelProperty("服务商等级")
    private Integer dealingsLevel;

    @ApiModelProperty("公司网址")
    private String dealingsWebsite;

    @ApiModelProperty("启用禁用  0启用 1禁用")
    private Integer status;

    @ApiModelProperty("组织机构id")
    private Long orgId;

    @ApiModelProperty("创建人姓名")
    private String createName;

}
