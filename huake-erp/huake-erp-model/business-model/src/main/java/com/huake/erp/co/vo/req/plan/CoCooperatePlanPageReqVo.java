package com.huake.erp.co.vo.req.plan;

import com.huake.erp.model.base.vo.PageVO;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serializable;

/**
 * 外部模块查询计划分页参数
 *
 * @author zhangfan
 * @since 2024-04-01
 */
@Setter
@Getter
@ToString
@EqualsAndHashCode(callSuper = true)
@ApiModel(value = "CoCooperatePlanPageReqVo", description = "计划管理请求对象")
public class CoCooperatePlanPageReqVo extends PageVO implements Serializable {

    /**
     * 外部数据主键id
     */
    @ApiModelProperty("外部数据主键id")
    private Long id;

    @ApiModelProperty("外部数据类型，1:会议  3：任务")
    private Integer correlationToType;
}
