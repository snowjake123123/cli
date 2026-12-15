package com.huake.erp.asset.vo.req;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.huake.erp.model.base.vo.PageVO;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;
import java.util.List;

/**
 * 资产归还单分页/漏斗入参
 * <p>
 * 排序与领用单同一口径（{@code PageVO.sorts}，白名单写在 XML 的 returnOrderBy 片段）。
 *
 * @author heyangyang
 * @since 2026-10-25
 */
@Getter
@Setter
@ToString
@ApiModel(value = "AssetReturnOrderPageVo", description = "资产归还单分页/漏斗入参")
public class AssetReturnOrderPageVo extends PageVO implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty("日期类型 1单据日期 2归还日期，不传按单据日期")
    private Integer dateType;

    @ApiModelProperty("日期范围起")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date startDate;

    @ApiModelProperty("日期范围止（后端补到当天 23:59:59）")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date endDate;

    @ApiModelProperty("审批状态漏斗 0审批中 1审核通过 2驳回 3异常关闭 4未提交 5已取消 7拒绝")
    private List<Integer> flowStatusList;

    @ApiModelProperty("制单人漏斗，0=未填写")
    private List<Long> preparedByList;

    @ApiModelProperty("制单部门漏斗，0=未填写")
    private List<Long> preparedDeptList;

    @ApiModelProperty("归还人漏斗，0=未填写")
    private List<Long> returnUserList;

    @ApiModelProperty("归还部门漏斗，0=未填写")
    private List<Long> returnDeptList;

    @ApiModelProperty("接收人漏斗，0=未填写")
    private List<Long> receiverList;

    @ApiModelProperty("资产分类漏斗（命中明细任一分类即返回，精确匹配不含子级）")
    private List<Long> categoryIdList;

    @ApiModelProperty("左树选中分类id，后端自动含子树；0或不传=全部分类")
    private Long categoryId;

    @ApiModelProperty(value = "左树分类id集合（含子树），后端注入", hidden = true)
    private transient List<Long> treeCategoryIds;

    @ApiModelProperty("关联资产领用单id：仅明细放大镜「按领用单取未归还明细」用，不参与归还单列表筛选")
    private Long selectReceiveOrderId;
}
