package com.huake.erp.crm.vo.req;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.huake.erp.model.base.vo.PageVO;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;
import java.util.Date;
import java.util.List;

/**
 * 回收站数据
 *
 * @author heyangyang
 * @since 2023-07-28
 */
@Getter
@Setter
@EqualsAndHashCode(callSuper = true)
public class CrmCustomerBaseRecyclePageSelVo extends PageVO implements Serializable {

    /**
     * 组织id
     */
    @ApiModelProperty(value = "组织Id", hidden = true)
    private Long orgId;

    /**
     * 回收站类型：0 正常数据 1 回收站数据
     */
    @ApiModelProperty(value = "回收站类型：0 正常数据 1 回收站数据", hidden = true)
    private List<Integer> recycleTypeList;


    @ApiModelProperty(value = "时间查询类型 1 创建时间 2 分管时间 3 联系时间 4 释放时间 5 收藏时间 6 删除时间 ")
    private Integer dateType;

    /**
     * 创建时间开始
     */
    @ApiModelProperty("创建时间开始 格式 yyyy-MM-dd")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date startDate;

    /**
     * 创建时间结束
     */
    @ApiModelProperty("创建时间结束 格式 yyyy-MM-dd")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date endDate;

    @ApiModelProperty("语言版本")
    private String lang;
}
