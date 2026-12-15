package com.huake.erp.product.vo.req;

import com.baomidou.mybatisplus.annotation.TableField;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.huake.erp.model.base.vo.PageVO;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;
import java.util.Date;
import java.util.List;

/**
 * BOM清单分页查询条件
 *
 * @author heyangyang
 * @since 2025-07-01
 */

@Getter
@Setter
public class PdBomPageReqVo extends PageVO implements Serializable {

    @ApiModelProperty(value = "0 启用 1 禁用")
    @TableField("bom_status")
    private List<Integer> bomStatusList;

    @ApiModelProperty(value = "BOM分级")
    private List<Integer> bomGradeList;

    @ApiModelProperty(value = "创建人")
    private List<Long> createByList;

    @ApiModelProperty(value = "BOM分类id")
    private Long categoryId;

    @ApiModelProperty(value = "BOM分类id集合", hidden = true)
    private List<Long> categoryIdList;

    @ApiModelProperty("开始时间")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date startDate;

    @ApiModelProperty("结束时间")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date endDate;

    @ApiModelProperty(value = "创建日期排序 asc 升序  desc降序")
    private String createTimeSort;

}
