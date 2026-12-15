package com.huake.erp.product.vo.req;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.huake.erp.model.base.vo.PageVO;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.constraints.NotNull;
import java.io.Serial;
import java.util.Date;
import java.util.List;
import java.util.Set;

/**
 * 主营行业查询分页条件
 *
 * @author jiangzc
 * @since 2023-02-14
 */
@Getter
@Setter
@ToString
@EqualsAndHashCode(callSuper = true)
@ApiModel(value = "ProductIndustryPageVo", description = "主营行业查询分页条件")
public class ProductIndustryPageVo extends PageVO {
    @Serial
    private static final long serialVersionUID = -4821121077556138406L;

    @ApiModelProperty("选择的行业分类id")
    @NotNull(message = "{NotNull.ProductIndustryPageVo.categoryId}")
    private Long categoryId;

    @ApiModelProperty("启用状态，启用为0，禁用为1")
    private Integer enabledDisabled;

    @ApiModelProperty("创建时间开始 格式 yyyy-MM-dd")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date createTimeStart;

    @ApiModelProperty("创建时间结束 格式 yyyy-MM-dd")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date createTimeEnd;

    /**
     * true-当前，false-全部
     */
//    @ApiModelProperty("分类筛选icon")
//    private Boolean onlyMySelf;

    @ApiModelProperty("是否全部")
    private Boolean isAllCategory;

    @ApiModelProperty("主营行业id集合")
    private Set<Long> industryIds;
    
    @ApiModelProperty(name = "品牌Id")
    private List<Long> brandIdList;
}
