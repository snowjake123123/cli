package com.huake.erp.business.vo.req;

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
 * 电商出库单分页查询入参
 *
 * @author 杨海生
 * @since 2026-04-22
 */
@Getter
@Setter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@ApiModel(value = "BizEcommerceOutboundPageReqVo", description = "电商出库单分页查询入参")
public class BizEcommerceOutboundPageReqVo extends PageVO {

    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty(value = "主键id集合", hidden = true)
    private List<Long> ids;

    @ApiModelProperty("单据日期开始")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date billTimeStart;

    @ApiModelProperty("单据日期结束")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date billTimeEnd;

    @ApiModelProperty(value = "单据日期排序标记,0 降序 1 升序")
    private Integer billDateSortMark;

    @ApiModelProperty(value = "提交日期排序标记,0 降序 1 升序")
    private Integer submitDateSortMark;

    @ApiModelProperty(value = "查询范围 1-我的电商出库 2-团队电商出库")
    private Integer permissionScope;

    @ApiModelProperty("单据状态")
    private List<Integer> billStatusList;

    @ApiModelProperty("制单人id集合")
    private List<Long> preparedByList;

    @ApiModelProperty("源单类型集合")
    private List<Integer> sourceBillTypeList;

    @ApiModelProperty("源制单人id集合")
    private List<Long> sourcePreparedByList;

    @ApiModelProperty("审核状态集合")
    private List<Integer> flowStatusList;

    @ApiModelProperty("收款状态集合")
    private List<Integer> receiptStatusList;
}
