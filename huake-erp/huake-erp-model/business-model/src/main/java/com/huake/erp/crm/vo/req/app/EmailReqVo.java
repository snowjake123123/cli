package com.huake.erp.crm.vo.req.app;

import com.huake.erp.model.base.vo.KeywordVo;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;
import java.util.List;

/**
 * 查询邮件信息
 *
 * @author heyangyang
 * @since 2024-01-17
 */
@Getter
@Setter
@ApiModel(value = "EmailReqVo", description = "查询邮件信息请求参数")
public class EmailReqVo extends KeywordVo implements Serializable {

    /**
     * 档案id集合
     */
    @ApiModelProperty("档案id集合")
    private List<Long> archiveIdList;

    /**
     * 用户id集合
     */
    @ApiModelProperty("用户id集合")
    private List<Long> accountIdList;
}
