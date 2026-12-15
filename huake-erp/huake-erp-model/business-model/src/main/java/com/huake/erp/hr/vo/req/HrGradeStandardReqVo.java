package com.huake.erp.hr.vo.req;

import com.huake.erp.model.base.vo.PageVO;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.util.List;

/**
 * 通用职级标准请求参数
 *
 * @author lwk
 * @since 2026-06-15
 */
@Data
@EqualsAndHashCode(callSuper = true)
@ApiModel(value = "HrGradeStandardReqVo", description = "通用职级标准请求参数")
public class HrGradeStandardReqVo extends PageVO {

    @ApiModelProperty(value = "职级代码")
    private String levelCode;

    @ApiModelProperty(value = "职级名称")
    private String levelName;

    @ApiModelProperty(value = "适用岗位")
    private String postName;

    @ApiModelProperty(value = "职级层级")
    private Integer levelRank;

    @ApiModelProperty(value = "职级通道ID")
    private Long channelId;

    @ApiModelProperty(value = "状态：-1-未发布，0-已发布，1-已失效")
    private List<Integer> statuses;

    @ApiModelProperty(value = "创建人漏斗过滤")
    private List<Long> funnelCreateBys;

    @ApiModelProperty(value = "更新人漏斗过滤")
    private List<Long> funnelUpdateBys;

    @ApiModelProperty(value = "版本号漏斗过滤")
    private List<String> funnelVersionCodes;

    @ApiModelProperty("职级层级")
    private List<Integer> levelRanks;

    @ApiModelProperty(value = "权限范围内的岗位", hidden = true)
    private List<Long> visiblePostIds;

    @ApiModelProperty("主键id集合")
    private List<Long> ids;
}
