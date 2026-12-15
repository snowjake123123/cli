package com.huake.erp.bp.vo.req.app;

import com.huake.erp.model.base.vo.PageVO;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.util.List;

/**
 * app端邮件获取业务伙伴档案信息请求实体类
 *
 * @author yuan.y
 * @version 1.0
 * @since 2024-01-19
 */
@Getter
@Setter
@ToString
@ApiModel("app端邮件获取业务伙伴档案信息请求实体类")
public class BpAppArchivesReqVo extends PageVO {
    @Serial
    private static final long serialVersionUID = -6120312914431023266L;

    @ApiModelProperty("业务伙伴类型")
    private Integer type;

    @ApiModelProperty("分类id集合")
    private List<Long> categoryIds;

}
