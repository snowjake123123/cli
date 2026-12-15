package com.huake.erp.co.vo.req;

import com.huake.erp.co.entity.CoDocument;
import com.huake.erp.model.system.vo.req.BizFileReq;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.constraints.NotNull;
import javax.validation.constraints.Size;
import java.io.Serial;
import java.util.List;

/**
 * 文档新增/修改文档
 *
 * @author heyangyang
 * @since 2023-06-30
 */
@Setter
@Getter
@ToString
@EqualsAndHashCode(callSuper = true)
@ApiModel(value = "CoDocumentUpsertVo", description = "文档新增/修改请求对象")
public class CoDocumentUpsertVo extends CoDocument {

    @Serial
    private static final long serialVersionUID = -7954763279653496710L;
    /**
     * 文档分类集合
     */
    @ApiModelProperty("文档分类id集合")
    @NotNull(message = "{NotNull.CoDocumentUpsertVo.categoryIds}")
    @Size(min = 1, message = "{Size.CoDocumentUpsertVo.categoryIds}")
    private List<Long> categoryIds;

    /**
     * 附件信息
     */
    @ApiModelProperty("附件信息")
    private BizFileReq fileReq;

}
