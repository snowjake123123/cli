package com.huake.erp.business.print;

import com.huake.erp.model.base.model.PrintModel;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;

/**
 * 打印数据需要的数据
 *
 * @author heyangyang
 * @since 2024-08-13
 */
@ToString
@Getter
@Setter
public class BizAttachmentVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 5417857637469260388L;

    /**
     * 附件名稱
     */
    private String fileName;

    /**
     * 数据类型
     */
    private PrintModel object;

}
