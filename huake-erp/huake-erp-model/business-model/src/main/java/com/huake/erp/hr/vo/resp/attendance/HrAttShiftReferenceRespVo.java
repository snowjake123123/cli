package com.huake.erp.hr.vo.resp.attendance;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.util.List;

/**
 * 修改和删除班次共用的实时引用预检，不冻结名单令牌。
 *
 * @author lwk
 * @since 2026-10-15
 */
@Getter
@Setter
@ApiModel("班次引用预检")
public class HrAttShiftReferenceRespVo {

    /**
     * 本次预检的稳定班次主档ID集合，按请求顺序去重。
     */
    @ApiModelProperty("本次预检的班次ID集合，已去重")
    private List<Long> shiftIds;

    /**
     * 本次所有班次合并后的去重引用组数量。
     */
    @ApiModelProperty("引用组数量")
    private Integer referenceCount;

    /**
     * 完整去重名单，客户端可折叠显示。
     */
    @ApiModelProperty("引用组完整名单")
    private List<HrAttShiftReferenceGroupRespVo> groups;

    /**
     * 本次读取是否允许删除整批班次，删除事务仍会复查。
     */
    @ApiModelProperty("是否可删除")
    private Boolean canDelete;
}
