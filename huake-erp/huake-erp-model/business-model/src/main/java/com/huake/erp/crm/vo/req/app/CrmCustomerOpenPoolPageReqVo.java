package com.huake.erp.crm.vo.req.app;

import com.huake.erp.model.base.vo.PageVO;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;
import java.util.List;

/**
 * 公海客户分页查询
 *
 * @author heyangyang
 * @since 2024-01-31
 */

@Getter
@Setter
@EqualsAndHashCode(callSuper = true)
@ApiModel(value = "CrmCustomerPageVo", description = "CrmCustomerPageVo对象")
public class CrmCustomerOpenPoolPageReqVo extends PageVO implements Serializable {

    /**
     * 客户所属部门
     */
    @ApiModelProperty("客户所属部门")
    private Long deptId;

    /**
     * 客户成交状态
     */
    @ApiModelProperty("客户成交状态")
    private Integer dealStatus;

    /**
     * 客户跟进状态
     */
    @ApiModelProperty("客户跟进状态")
    private String traceStatus;

    /**
     * 客户业务类型
     */
    @ApiModelProperty("客户等级")
    private Integer customerLevel;

    /**
     * 原分管人id集合
     */
    @ApiModelProperty("原分管人id集合，支持多选")
    private List<Long> chargeUserIds;

    /**
     * 负责人id
     */
    @ApiModelProperty(value = "部门ids", hidden = true)
    private List<Long> deptIds;

    /**
     * 联系时间排序：asc 升序，desc 降序，空值使用默认排序
     */
    @ApiModelProperty(value = "联系时间排序：asc 升序，desc 降序，空值使用默认排序", allowableValues = "asc,desc")
    private String contactDataSort;

    /**
     * 释放时间排序：asc 升序，desc 降序，空值使用默认排序
     */
    @ApiModelProperty(value = "释放时间排序：asc 升序，desc 降序，空值使用默认排序", allowableValues = "asc,desc")
    private String releaseDataSort;
}
