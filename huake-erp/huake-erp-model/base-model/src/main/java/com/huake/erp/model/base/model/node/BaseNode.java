package com.huake.erp.model.base.model.node;

import cn.hutool.core.util.ArrayUtil;
import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

/**
 * @author xiaokang
 * @since 2022-11-24
 */
@Data
public class BaseNode implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 主键ID
     */
    protected Long id;

    /**
     * 父节点ID
     */
    protected Long parentId;

    /**
     * 子孙节点
     */
    @JsonInclude(JsonInclude.Include.NON_EMPTY)
    private List<BaseNode> children = new ArrayList<>();

    /**
     * 是否有子孙节点
     */
    @JsonInclude(JsonInclude.Include.NON_EMPTY)
    private Boolean hasChildren;

    /**
     * 节点总数
     */
    private Long itemCount;


    public Long getItemCount() {
        return itemCount;
    }


    public void setItemCount(Long itemCount) {
        this.itemCount = itemCount;
    }

    /**
     * 是否有子孙节点
     *
     * @return TRUE or FALSE
     */
    public Boolean getHasChildren() {
        if (ArrayUtil.isEmpty(children)) {
            return true;
        } else {
            return this.hasChildren;
        }
    }

}
