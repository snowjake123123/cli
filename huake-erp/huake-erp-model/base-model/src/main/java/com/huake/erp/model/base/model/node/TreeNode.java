package com.huake.erp.model.base.model.node;

import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;

/**
 * 树型节点类
 *
 * @author xiaokang
 * @since 2022-12-22
 */
@Getter
@Setter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
public class TreeNode extends BaseNode {

    @Serial
    private static final long serialVersionUID = 1L;

    private String title;

    private String code;
    private Long leader;

    private String type;
    private Integer status;

}
