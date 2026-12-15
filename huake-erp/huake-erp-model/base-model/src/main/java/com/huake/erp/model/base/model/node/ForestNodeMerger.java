package com.huake.erp.model.base.model.node;

import com.huake.erp.model.base.constants.NumberConstants;

import java.util.List;

/**
 * tree工具类
 *
 * @author xiaokang
 * @since 2022-11-03
 */
public final class ForestNodeMerger {
    private ForestNodeMerger() {
    }

    /**
     * 将节点数组归并为一个森林（多棵树）（填充节点的children域）
     * 时间复杂度为O(n^2)
     *
     * @param items 节点域
     * @param <T>   T 泛型标记
     * @return 多棵树的根节点集合
     */
    public static <T extends BaseNode> List<T> merge(List<T> items) {
        ForestNodeManager<T> forestNodeManager = new ForestNodeManager<>(items);
        items.forEach(forestNode -> {
            if (!NumberConstants.LONG_ZERO.equals(forestNode.getParentId())) {
                BaseNode node = forestNodeManager.getTreeNodeAT(forestNode.getParentId());
                if (node != null) {
                    node.getChildren().add(forestNode);
                } else {
                    forestNodeManager.addParentId(forestNode.getId());
                }
            }
        });
        return forestNodeManager.getRoot();
    }

    /**
     * 合并树
     *
     * @param items 树结构数据
     * @param <T>   t
     * @return #{@link BaseNode}
     */
    public static <T extends BaseNode> List<T> mergeC(List<T> items) {
        items.forEach(v -> v.setItemCount(sumTotal(v.getChildren(), v.getItemCount())));
        return items;
    }


    /**
     * 计算总数
     *
     * @param baseNodes 树节点
     * @param sum       总数
     * @return 总数
     */
    public static Long sumTotal(List<BaseNode> baseNodes, Long sum) {
        for (BaseNode baseNode : baseNodes) {
            List<BaseNode> children = baseNode.getChildren();
            if (children != null && !children.isEmpty()) {
                sum = sumTotal(children, sum);
            } else {
                sum += baseNode.getItemCount();
            }
        }
        return sum;
    }
}
