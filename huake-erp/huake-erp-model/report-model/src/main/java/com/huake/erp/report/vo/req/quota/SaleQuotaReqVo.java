package com.huake.erp.report.vo.req.quota;

import com.huake.erp.model.base.vo.PageVO;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * 目标查询参数
 *
 * @author kimi
 * @since 2025-11-24
 **/
@Data
@ApiModel(value = "SaleQuotaReqVo", description = "目标查询参数")
public class SaleQuotaReqVo extends PageVO implements Serializable {

    @Serial
    private static final long serialVersionUID = -5141206646552212615L;

    @ApiModelProperty("部门id")
    private Long deptId;
    
    @ApiModelProperty("用户id")
    private Long userId;
    
    @ApiModelProperty("年")
    private Integer year;


    @ApiModelProperty("月份")
    private List<Integer> months;
}
