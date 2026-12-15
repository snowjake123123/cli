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
 * 资产档案分页/统计/漏斗入参
 * <p>
 * 排序方式与开票申请等既有分页接口一致，走父类 {@code PageVO} 的 {@code sorts}（不再单列 xxxSort 字段）：
 * {@code sortKey} 用响应字段名的驼峰写法，{@code sortValue} 取 {@code asc} / {@code desc}（大小写不敏感），
 * 数组顺序即优先级，支持多列。
 * 可排序列的列名映射固定写在 XML 的 assetOrderBy 片段里，Java 侧不拼排序片段；
 * 片段未列出的字段不参与排序，按默认排序返回。
 *
 * @author heyangyang
 * @since 2026-10-14
 */
@Getter
@Setter
@ToString
@ApiModel(value = "AssetInfoPageVo", description = "资产档案分页/统计/漏斗入参")
public class AssetInfoPageVo extends PageVO implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty("勾选导出的档案id集合：仅导出接口生效（带 ids 就只按 ids 取数，其余筛选条件整组忽略），列表/统计卡/漏斗收到也忽略")
    private List<Long> ids;

    @ApiModelProperty("左树选中分类id，后端自动含子树；0或不传=全部分类")
    private Long categoryId;

    @ApiModelProperty("日期类型 1创建日期 2领用日期 3入库日期 4购置日期")
    private Integer dateType;

    @ApiModelProperty("日期范围起")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date startDate;

    @ApiModelProperty("日期范围止")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date endDate;

    @ApiModelProperty("资产权属漏斗 1自有 2租用 3借入")
    private List<Integer> ownershipList;

    @ApiModelProperty("资产状态漏斗 1在库 2在用 3维修中 4已处置")
    private List<Integer> assetStatusList;

    @ApiModelProperty("资产来源漏斗 1采购 2期初建账 3盘盈 4调入 5租入 6捐赠 7其他")
    private List<Integer> sourceTypeList;

    @ApiModelProperty("使用人漏斗，0=未填写")
    private List<Long> useUserIdList;

    @ApiModelProperty("使用部门漏斗，0=未填写")
    private List<Long> useDeptIdList;

    @ApiModelProperty("创建人漏斗，0=未填写")
    private List<Long> createByList;

    @ApiModelProperty("资产分类漏斗（精确匹配，不含子级）")
    private List<Long> categoryIdList;

    @ApiModelProperty("存放地点漏斗")
    private List<String> locationList;

    @ApiModelProperty("供应商漏斗，按供应商名称匹配，「空」文案=未填写")
    private List<String> supplierNameList;

    @ApiModelProperty(value = "左树分类id集合（含子树），后端注入", hidden = true)
    private transient List<Long> treeCategoryIds;

    @ApiModelProperty(value = "分类授权可见集，后端注入", hidden = true)
    private transient List<Long> authCategoryIds;

    @ApiModelProperty(value = "是否按分类授权过滤，后端注入", hidden = true)
    private transient Boolean filterByCategoryAuth;
}
