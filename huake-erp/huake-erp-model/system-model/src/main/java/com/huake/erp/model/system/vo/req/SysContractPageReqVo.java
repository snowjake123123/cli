package com.huake.erp.model.system.vo.req;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.huake.erp.model.base.vo.PageVO;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.util.Date;
import java.util.List;

/**
 * 合同列表分页查询条件
 */
@Getter
@Setter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@ApiModel("合同列表分页查询条件封装")
public class SysContractPageReqVo extends PageVO {

    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty(value = "合同类型 (1行政合同 2业务合同 3商务合同)", required = true)
    private Integer contractType;

    @ApiModelProperty(value = "上级分类id", required = true)
    private Long parentId;

    @ApiModelProperty("多选分类的ID集合")
    private List<Long> categoryIdList;

    @ApiModelProperty("分类ID")
    private Long categoryId;

    @ApiModelProperty("时间类型 (1-签订时间 2-创建时间)")
    private Integer dateType;

    @ApiModelProperty("时间段-开始时间")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date createTimeStart;

    @ApiModelProperty("时间段-结束时间")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date createTimeEnd;

    @ApiModelProperty("单据类型 (精确匹配)")
    private List<Integer> billTypeList;

    @ApiModelProperty("是否查询回收站，默认false")
    private Boolean recycle = false;

    @ApiModelProperty("归档状态")
    private Integer archiveStatus;

    @ApiModelProperty("合同期限查询开始日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date contractStartDate;

    @ApiModelProperty("合同期限查询结束日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date contractEndDate;

}
