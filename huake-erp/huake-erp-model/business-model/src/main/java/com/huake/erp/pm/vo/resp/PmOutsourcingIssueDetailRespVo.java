package com.huake.erp.pm.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serializable;
import java.util.List;

/**
 * 发料单详情数据返回
 *
 * @author heyangyang
 * @since 2025-08-20
 */

@Getter
@Setter
@ToString(callSuper = true)
@ApiModel(value = "PmOutsourcingIssueRespVo", description = "生产发料单-物料信息")
public class PmOutsourcingIssueDetailRespVo implements Serializable {

    @ApiModelProperty("发料单基础信息")
    private PmOutsourcingIssueRespVo issue;

    @ApiModelProperty("发料单物料信息")
    private List<PmOutsourcingIssueMaterialRespVo> materialList;

}
