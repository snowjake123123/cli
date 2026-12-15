package com.huake.erp.crm.vo.req;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;

/**
 * 数据差异化查询
 *
 * @author heyangyang
 * @since 2022-12-30
 */
@Getter
@Setter
@ApiModel(value = "CrmConflictDifferentiatedReqVo 数据差异化信息")
public class CrmConflictDifferentiatedReqVo implements Serializable {

    /**
     * 合并客户id
     */
    @ApiModelProperty("合并客户id")
    private Long mergeCustomerId;

    /**
     * 保留客户id
     */
    @ApiModelProperty("保留客户id")
    private Long retainCustomerId;

    /**
     * 操作群体 1 团队 其他操作无需传参
     */
    @ApiModelProperty("操作群体 1 团队 其他操作无需传参")
    private Integer operatingGroup;

}
