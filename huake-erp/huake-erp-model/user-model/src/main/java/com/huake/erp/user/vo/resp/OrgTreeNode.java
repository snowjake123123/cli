package com.huake.erp.user.vo.resp;

import com.huake.erp.model.base.model.node.TreeNode;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;

import java.io.Serial;
import java.io.Serializable;

/**
 * 组织结构树结构
 *
 * @author xiaokang
 * @since 2022-12-22
 */
@Getter
@Setter
@EqualsAndHashCode(callSuper = true)
public class OrgTreeNode extends TreeNode implements Serializable {

    @Serial
    private static final long serialVersionUID = 8379710551371435041L;

    private Long orgId;

}
