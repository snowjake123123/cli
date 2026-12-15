package com.huake.erp.crm.vo.req;

import com.huake.erp.model.base.vo.PageVO;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;
import java.util.Date;
import java.util.List;

/**
 * 客户操作记录搜索条件
 *
 * @author heyangyang
 * @since 2023-03-20
 */

@Getter
@Setter
@EqualsAndHashCode(callSuper = true)
@ApiModel(value = "CrmOperationRecordPageVo", description = "客户操作记录搜索条件")
public class CrmOperationRecordPageVo extends PageVO implements Serializable {

    /**
     * 查询的客户id信息
     */
    @ApiModelProperty("查询的客户id信息")
    private List<Long> customerIds;

    /**
     * 组织id
     */
    @ApiModelProperty(value = "组织id", hidden = true)
    private Long orgId;


    /**
     * 客户类型 1 我的客户  2 团队客户
     */
    @ApiModelProperty("客户类型 1 我的客户  2 团队客户")
    private Integer customerType;

    /**
     * 查询范围
     */
    @ApiModelProperty(value = "查询范围 1 私海客户 2 客户商机 3 新增客户 4 监管客户 5 重点客户 6 公海客户 7 静默客户 8 黑名单 9 我的收藏 11 回收站")
    private Integer range;

    /**
     * 新增客户时间范围
     */
    @ApiModelProperty(value = "新增客户时间范围", hidden = true)
    private Date newCustomerDate;

    /**
     * 漏斗筛选的操作类型
     */
    @ApiModelProperty("操作类型")
    private List<Integer> operateTypes;

}
