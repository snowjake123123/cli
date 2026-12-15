package com.huake.erp.model.workflow.vo.resp;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * @author wangkai
 * @since 2023-08-31
 */
@Data
public class PcsStartResult implements Serializable {
    @Serial
    private static final long serialVersionUID = 5285188186477953426L;

    private Long modelId;

    private Long instId;

    private Long executionId;

    private boolean result;
}
