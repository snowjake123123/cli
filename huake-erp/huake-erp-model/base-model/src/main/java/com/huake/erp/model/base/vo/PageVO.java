package com.huake.erp.model.base.vo;

import com.huake.erp.model.base.constants.CommonConstants;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.util.List;

/**
 * 分页数据封装
 *
 * @author heyangyang
 * @since 2022-11-24
 */

@Setter
@Getter
@EqualsAndHashCode(callSuper = true)
@ToString(callSuper = true)
public class PageVO extends KeywordVo {

    @Serial
    private static final long serialVersionUID = 5962876440745945144L;

    /**
     * 当前页
     */
    @ApiModelProperty("页数")
    private Integer pageNum = CommonConstants.DEFAULT_PAGE_NUM;

    /**
     * 条数
     */
    @ApiModelProperty("每页显示条数")
    private Integer pageSize = CommonConstants.DEFAULT_PAGE_SIZE;

    @ApiModelProperty("字段排序")
    private List<SortVO> sorts;


    @ApiModelProperty("漏斗字段排序")
    private List<String> funnelSorts;

}
