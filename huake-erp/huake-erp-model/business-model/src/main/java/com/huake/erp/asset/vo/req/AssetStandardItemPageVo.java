package com.huake.erp.asset.vo.req;

import com.huake.erp.model.base.vo.PageVO;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.util.List;

/**
 * 资产标准规格物品分页入参
 * <p>
 * 排序方式与开票申请等既有分页接口一致，走父类 {@code PageVO} 的 {@code sorts}（不再单列 xxxSort 字段）：
 * {@code sortKey} 用响应字段名的驼峰写法，{@code sortValue} 取 {@code asc} / {@code desc}（大小写不敏感），
 * 数组顺序即优先级，支持多列。
 * 可排序列的列名映射固定写在 XML 的 standardItemOrderBy 片段里，Java 侧不拼排序片段；
 * 片段未列出的字段不参与排序，按默认排序返回。
 *
 * @author heyangyang
 * @since 2026-10-14
 */
@Getter
@Setter
@ToString(callSuper = true)
@ApiModel(value = "AssetStandardItemPageVo", description = "资产标准规格物品分页入参")
public class AssetStandardItemPageVo extends PageVO {

    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty("资产分类id集合，命中任一分类即返回")
    private List<Long> categoryIdList;

    @ApiModelProperty("状态集合 0启用 1停用")
    private List<Integer> statusList;
}
