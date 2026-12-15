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
 * 资产入库单分页/漏斗入参
 * <p>
 * 排序方式与开票申请等既有分页接口一致，走父类 {@code PageVO} 的 {@code sorts}（不再单列 xxxSort 字段）：
 * {@code sortKey} 用响应字段名的驼峰写法，{@code sortValue} 取 {@code asc} / {@code desc}，数组顺序即优先级，支持多列。
 * 可排序列的列名映射固定写在 XML 的 entryOrderBy 片段里，Java 侧不拼排序片段；
 * 片段未列出的字段不参与排序，按默认排序返回。
 *
 * @author heyangyang
 * @since 2026-10-14
 */
@Getter
@Setter
@ToString
@ApiModel(value = "AssetEntryOrderPageVo", description = "资产入库单分页/漏斗入参")
public class AssetEntryOrderPageVo extends PageVO implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty("单据日期起（按 bill_date）")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date startDate;

    @ApiModelProperty("单据日期止（后端补到当天 23:59:59）")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date endDate;

    @ApiModelProperty("审批状态漏斗 0审批中 1审核通过 2驳回 3异常关闭 4未提交 5已取消 7拒绝")
    private List<Integer> flowStatusList;

    @ApiModelProperty("入库类型漏斗 1采购入库 2调拨入库 3盘盈入库 4捐赠入库，-99=未设置")
    private List<Integer> entryTypeList;

    @ApiModelProperty("制单人漏斗，0=未填写")
    private List<Long> preparedByList;

    @ApiModelProperty("制单部门漏斗，0=未填写")
    private List<Long> preparedDeptList;

    @ApiModelProperty("验收人漏斗，0=未填写")
    private List<Long> acceptUserList;

    @ApiModelProperty("验收部门漏斗，0=未填写")
    private List<Long> acceptDeptList;

    @ApiModelProperty("供应商漏斗，按供应商名称匹配，「空」文案=未填写")
    private List<String> supplierNameList;

    @ApiModelProperty("资产分类漏斗（单选一个分类，明细挂到该分类即命中，精确匹配不含子级；0=全部）")
    private Long categoryId;
}
