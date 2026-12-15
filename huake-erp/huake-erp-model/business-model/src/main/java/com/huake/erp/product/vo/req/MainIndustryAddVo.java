package com.huake.erp.product.vo.req;

import com.huake.erp.model.base.validation.UpdateGroup;
import com.huake.erp.model.system.vo.req.BizFileReq;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * @author jiangzc
 * @since 2023-02-16
 */

@Getter
@Setter
@ToString
public class MainIndustryAddVo implements Serializable {

    @Serial
    private static final long serialVersionUID = -6686227958532884156L;

    @ApiModelProperty("id，新增不传，修改必填")
    @NotNull(groups = {UpdateGroup.class}, message = "{NotNull.MainIndustryAddVo.industryId}")
    private Long industryId;

    @ApiModelProperty(name = "主营行业编码")
    private String industryCode;

    @ApiModelProperty(name = "主营行业版本号")
    private String industryVersion;

    @ApiModelProperty("行业名称")
    @NotBlank(message = "{NotBlank.MainIndustryAddVo.name}")
    private String name;

    @ApiModelProperty("行业分类")
    @NotNull(message = "{NotNull.MainIndustryAddVo.categoryIds}")
    private List<Long> categoryIds;

    @ApiModelProperty(name = "中文应用方案关联文件id")
    private Long fileId;

    @ApiModelProperty(name = "英文应用方案关联文件id")
    private Long enFileId;

    @ApiModelProperty("行业简介")
    private String introduction;

    @ApiModelProperty("行业备注")
    private String remarks;

    @ApiModelProperty("附件信息")
    private BizFileReq fileReq;
    
    @ApiModelProperty(name = "品牌")
    private Long brandId;
}
