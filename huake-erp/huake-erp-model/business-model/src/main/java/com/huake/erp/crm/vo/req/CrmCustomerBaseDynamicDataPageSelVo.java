package com.huake.erp.crm.vo.req;

import com.fasterxml.jackson.annotation.JsonIgnore;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.util.List;

/**
 * 客户分页查询条件
 *
 * @author heyangyang
 * @since 2022-12-02
 */
@Getter
@Setter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@ApiModel(value = "CrmCustomerBaseDynamicDataPageSelVo", description = "CrmCustomerBaseDynamicDataPageSelVo对象")
public class CrmCustomerBaseDynamicDataPageSelVo extends CrmCustomerBasePageSelVo {

    @Serial
    private static final long serialVersionUID = 5519443421510598331L;

    /**
     * 创建时间排序方式 asc 升序 desc 降序
     */
    @ApiModelProperty(value = "创建时间排序方式 asc 升序 desc 降序")
    private String createDateSort;

    /**
     * 更新时间排序方式 asc 升序 desc 降序
     */
    @ApiModelProperty(value = "更新时间排序方式 asc 升序 desc 降序")
    private String updateDateSort;

    /**
     * 联系时间排序方式 asc 升序 desc 降序
     */
    @ApiModelProperty(value = "联系时间排序方式 asc 升序 desc 降序")
    private String contactDataSort;

    /**
     * 释放时间 排序方式 asc 升序 desc 降序
     */
    @ApiModelProperty(value = "释放时间时间排序方式 asc 升序 desc 降序")
    private String releaseDataSort;

    @ApiModelProperty(value = "分管时间排序 asc 升序 desc 降序")
    private String minChargeDateSort;

    /**
     * 批量修改范围类型type:1修改勾选，2修改全部
     */
    @ApiModelProperty(value = "批量修改范围类型type:1修改勾选，2修改全部")
    private Integer editType;

    @ApiModelProperty("修改批次id")
    private String editId;

    @ApiModelProperty("operateType 操作类型：1批量修改，2交接")
    private Integer operateType;

    /**
     * 是否忽略权限
     */
    private Boolean ignorePermission = false;

    /**
     * 客户商机五类原因筛选；取值 1 至 5，多选按 OR 匹配。
     */
    @ApiModelProperty(value = "待跟进原因类别：1未跟进、2未下单、3来信、4指导建议、5日程；多选按 OR 匹配")
    private List<Integer> reasonTypes;

    /**
     * 标记私海与公海合并列表，仅供服务端在 SQL 中对齐分管记录筛选口径。
     */
    @JsonIgnore
    @ApiModelProperty(hidden = true)
    private Boolean privateOpenPageQuery;
}
