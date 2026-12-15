package com.huake.erp.bp.vo.resp;

import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

/**
 * @author yuan.y
 * @version 1.0
 * @since 2023-02-17
 */
@Getter
@Setter
@ToString
public class BpCategoryTreeDepthVo {

    /**
     * 树的深度
     */
    private Integer treeDepth;

    /**
     * 自身以及子节点的所有id集合
     */
    private String childIds;

}
