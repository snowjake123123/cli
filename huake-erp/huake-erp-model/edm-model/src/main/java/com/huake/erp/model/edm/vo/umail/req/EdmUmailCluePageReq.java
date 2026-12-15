package com.huake.erp.model.edm.vo.umail.req;

import com.huake.erp.model.base.vo.PageVO;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.util.List;

/**
 * UMail客群新建时动态查询线索分页参数
 *
 * @author lwk
 * @since 2026-03-19
 */
@Data
@EqualsAndHashCode(callSuper = true)
@ApiModel("UMail客群线索分页查询参数")
public class EdmUmailCluePageReq extends PageVO {

    @ApiModelProperty("搜索关键词(名称、邮箱、公司等)")
    private String keyword;

    @ApiModelProperty("线索画像筛选条件")
    private List<EdmUmailAdvancedConditionVo> clueProfile;

    @ApiModelProperty("排除线索ids")
    private List<Long> excludeClueIds;

    @ApiModelProperty("选择的线索ids")
    private List<Long> selectedClueIds;
}
