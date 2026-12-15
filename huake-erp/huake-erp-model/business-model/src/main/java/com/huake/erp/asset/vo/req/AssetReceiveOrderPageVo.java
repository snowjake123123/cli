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
 * 资产领用单分页/漏斗入参
 * <p>
 * 排序方式与采购单一致，走父类 {@code PageVO} 的 {@code sorts}（{@code sortKey} 用响应字段名驼峰写法，
 * {@code sortValue} 取 asc/desc，数组顺序即优先级）；可排序列固定写在 XML 的 receiveOrderBy 片段里，
 * 片段未列出的字段不参与排序。日期区间按 {@code dateType} 切换列，与档案分页同口径。
 *
 * @author heyangyang
 * @since 2026-10-25
 */
@Getter
@Setter
@ToString
@ApiModel(value = "AssetReceiveOrderPageVo", description = "资产领用单分页/漏斗入参")
public class AssetReceiveOrderPageVo extends PageVO implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty("日期类型 1单据日期 2领用日期，不传按单据日期")
    private Integer dateType;

    @ApiModelProperty("日期范围起")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date startDate;

    @ApiModelProperty("日期范围止（后端补到当天 23:59:59）")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date endDate;

    @ApiModelProperty("审批状态漏斗 0审批中 1审核通过 2驳回 3异常关闭 4未提交 5已取消 7拒绝")
    private List<Integer> flowStatusList;

    @ApiModelProperty("归还状态漏斗 0未归还 1部分归还 2全部归还")
    private List<Integer> returnStatusList;

    @ApiModelProperty("制单人漏斗，0=未填写")
    private List<Long> preparedByList;

    @ApiModelProperty("制单部门漏斗，0=未填写")
    private List<Long> preparedDeptList;

    @ApiModelProperty("领用人漏斗，0=未填写")
    private List<Long> receiveUserList;

    @ApiModelProperty("领用部门漏斗，0=未填写")
    private List<Long> receiveDeptList;

    @ApiModelProperty("使用人漏斗，0=未填写")
    private List<Long> useUserList;

    @ApiModelProperty("使用部门漏斗，0=未填写")
    private List<Long> useDeptList;

    @ApiModelProperty("资产分类漏斗（命中明细任一分类即返回，精确匹配不含子级）")
    private List<Long> categoryIdList;

    @ApiModelProperty("左树选中分类id，后端自动含子树；0或不传=全部分类")
    private Long categoryId;

    @ApiModelProperty(value = "左树分类id集合（含子树），后端注入", hidden = true)
    private transient List<Long> treeCategoryIds;
}
