package com.huake.erp.crm.vo.req.app;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;
import java.util.List;

/**
 * 移动端 客户列表数据获取
 *
 * @author heyangyang
 * @since 2024-01-26
 */

@Getter
@Setter
@EqualsAndHashCode(callSuper = true)
@ApiModel(value = "CrmCustomerPageVo", description = "CrmCustomerPageVo对象")
public class CrmCustomerNormalAppPageReqVo extends CrmCustomerBaseFunnelRangeReqVo implements Serializable {

    /**
     * 查询范围 1 我的 2 团队
     */
    @ApiModelProperty(value = "查询范围 1 我的 2 团队")
    private Integer type;

    /**
     * 客户类型 0：全部，1：待跟进，2：未成交，3：成交，4：重点
     */
    @ApiModelProperty("客户范围 0：全部，1：待跟进，2：未成交，3：成交，4：重点")
    private List<Integer> rangeList;

    /**
     * 客户类型集合
     */
    @ApiModelProperty(value = "客户类型集合")
    private List<String> customerTypeList;

    /**
     * 跟进状态
     */
    @ApiModelProperty(value = "跟进状态")
    private List<String> traceStatusList;

    /**
     * 客户等级 1 一星级 2 二星级 3 三星级 4 四星级 5 五星级
     */
    @ApiModelProperty(value = "客户等级 1 一星级 2 二星级 3 三星级 4 四星级 5 五星级")
    private List<Integer> customerLevelList;

    /**
     * 联系时间排序方式 asc 升序 desc 降序
     */
    @ApiModelProperty(value = "联系时间 desc 降序")
    private String contactDataSort;

    /**
     * 释放时间 排序方式 asc 升序 desc 降序
     */
    @ApiModelProperty(value = "释放时间时间排序方式 asc 升序")
    private String releaseDataSort;

}
