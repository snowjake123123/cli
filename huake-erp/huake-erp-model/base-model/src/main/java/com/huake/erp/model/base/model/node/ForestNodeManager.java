package com.huake.erp.model.base.model.node;

import com.huake.erp.model.base.constants.NumberConstants;

import java.util.ArrayList;
import java.util.List;

/**
 * 森林管理类
 *
 * @param <T> T
 * @author xiaokang
 * @since 2023-03-16
 */
public class ForestNodeManager<T extends BaseNode> {

    /**
     * 森林的所有节点
     */
    private final List<T> list;

    /**
     * 森林的父节点ID
     */
    private final List<Long> parentIds = new ArrayList<>();

    /**
     * 构造函数
     *
     * @param items obj
     */
    public ForestNodeManager(List<T> items) {
        list = items;
    }

    /**
     * 根据节点ID获取一个节点
     *
     * @param id 节点ID
     * @return 对应的节点对象
     */
    public BaseNode getTreeNodeAT(Long id) {
        for (BaseNode forestNode : list) {
            if (forestNode.getId().equals(id)) {
                return forestNode;
            }
        }
        return null;
    }

    /**
     * 增加父节点ID
     *
     * @param parentId 父节点ID
     */
    public void addParentId(Long parentId) {
        parentIds.add(parentId);
    }

    /**
     * 获取树的根节点(一个森林对应多颗树)
     *
     * @return 树的根节点集合
     */
    public List<T> getRoot() {
        List<T> roots = new ArrayList<>();
        for (T forestNode : list) {
            if (NumberConstants.LONG_ZERO.equals(forestNode.getParentId())
                    || parentIds.contains(forestNode.getId())) {
                roots.add(forestNode);
            }
        }
        return roots;
    }

}
