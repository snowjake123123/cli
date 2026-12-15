package com.huake.erp.wms.vo.search;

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
 * 其他出入库单模糊匹配请求入参
 *
 * @author kimi
 * @since 2023-04-03
 **/
@Getter
@Setter
@ToString(callSuper = true)
@ApiModel(description = "其他出入库单查询请求入参", value = "WmsOtherReqVo")
@EqualsAndHashCode(callSuper = true)
public class WmsOtherReqVo extends PageVO {

    @Serial
    private static final long serialVersionUID = 925192138077319208L;

    private Long checkId;
    /**
     * 创建时间开始
     */
    @ApiModelProperty("单据日期开始 格式 yyyy-MM-dd")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date billDateStart;
    /**
     * 创建时间结束
     */
    @ApiModelProperty("单据日期结束 格式 yyyy-MM-dd")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date billDateEnd;

    @ApiModelProperty("业务类型 1盘盈入库 2借调入库 3其他入库 4盘亏出库 5借调出库 6其他出库")
    private List<Integer> businessTypes;

    @ApiModelProperty("单据类型 14入库 15出库")
    private Integer billType;
    /**
     * 组织id
     */
    @ApiModelProperty(value = "组织id", hidden = true)
    private Long orgId;
    /**
     * 单据状态集合: 0 未完成 1执行中 2 已完成
     */
    @ApiModelProperty("单据状态集合: 1 未完成 2执行中 3 已完成 ")
    private List<Integer> billStatuses;
    /**
     * 审核状态集合 0 待审核 1 审核通过 2 审核驳回 3 异常关闭 4 未提交
     */
    @ApiModelProperty("审核状态集合 0 待审核 1 审核通过 2 审核驳回 3 异常关闭 4 未提交")
    private List<Integer> processStatuses;

    /**
     * 单据日期排序0 降序  1升序
     */
    @ApiModelProperty(value = "单据日期排序 0 降序  1升序")
    private Integer billDateSort;

    /**
     * 制单人id集合
     */
    @ApiModelProperty("制单人id集合")
    private List<Long> preparedList;
    /**
     * 创建人人id集合
     */
    @ApiModelProperty("创建人id集合")
    private List<Long> createList;

}
