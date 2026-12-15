package com.huake.erp.model.system.vo.resp;

import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

/**
 * 合同分类树深度（含子节点）
 */
@Getter
@Setter
@ToString
public class ContractCategoryTreeDepthVo {

    /**
     * 子树深度（含自身）
     */
    private Integer treeDepth;

    /**
     * 自身及子节点 id，逗号分隔
     */
    private String childIds;
}
