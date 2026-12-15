package com.huake.erp.crm.vo.req;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.util.List;

/**
 * 客户-我的收藏列表查询参数
 *
 * @author yuan.y
 * @version 1.0
 * @since 2025-03-05
 */
@Getter
@Setter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@ApiModel("客户-我的收藏列表查询参数")
public class CrmCustomerFavouriteSearchVo extends CrmCustomerBasePageSelVo {
    @Serial
    private static final long serialVersionUID = 3840060045818949757L;

    @ApiModelProperty("收藏人")
    private List<Long> favouriteUserIds;

    @ApiModelProperty("创建时间排序方式 asc 升序 desc 降序")
    private String createDateSort;

    @ApiModelProperty("更新时间排序方式 asc 升序 desc 降序")
    private String updateDateSort;

    @ApiModelProperty("联系时间排序方式 asc 升序 desc 降序")
    private String contactDataSort;

    @ApiModelProperty("释放时间时间排序方式 asc 升序 desc 降序")
    private String releaseDataSort;

    @ApiModelProperty("收藏时间排序方式 asc 升序 desc 降序")
    private String favouriteTime;

    @ApiModelProperty("分管人名称")
    private List<String> chargeUserNames;

    @ApiModelProperty("所在位置")
    private List<Integer> locations;

    @ApiModelProperty("所在位置是否选择了回收站")
    private Boolean isRecycle = Boolean.FALSE;

}
