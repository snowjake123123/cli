package com.huake.erp.model.base.vo;

import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;

/**
 * 分页数据封装
 *
 * @author heyangyang
 * @since 2022-11-24
 */

@Setter
@Getter
@EqualsAndHashCode
@ToString
public class SortVO implements Serializable {

    @Serial
    private static final long serialVersionUID = 5962876440745945144L;

    @ApiModelProperty("排序字段")
    private String sortKey;

    @ApiModelProperty("排序值")
    private String sortValue;

    /**
     * 设置排序方向（覆盖 Lombok 生成的 setter）。
     * <p>排序方向会被 Mapper XML 以 ${} 方式拼接到 ORDER BY，因此这里统一收口：
     * 仅放行 asc / desc（忽略大小写，保留前端原值以兼容 XML 中区分大小写的判断），其余值一律置空，
     * 防止 SQL 注入。</p>
     *
     * @param sortValue 前端传入的排序方向
     */
    public void setSortValue(String sortValue) {
        if (sortValue == null) {
            return;
        }
        // 只认 asc / desc，非法值置空后由各 Mapper 回落默认排序方向
        this.sortValue = "asc".equalsIgnoreCase(sortValue) || "desc".equalsIgnoreCase(sortValue) ? sortValue : null;
    }

}
