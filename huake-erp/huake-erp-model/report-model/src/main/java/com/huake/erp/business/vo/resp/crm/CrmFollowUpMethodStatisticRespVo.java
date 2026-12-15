package com.huake.erp.business.vo.resp.crm;

import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * 客户跟进方式分析报表返回数据
 *
 * @author heyangyang
 * @since 2025-04-23
 */
@Getter
@Setter
public class CrmFollowUpMethodStatisticRespVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 3204285750435803407L;

    @ApiModelProperty("顶部数据显示")
    private List<CrmStatisticCountRespVo> topList;

    @ApiModelProperty("线上跟进")
    private List<CrmStatisticCountRespVo> onlineList;

    @ApiModelProperty("面谈跟进")
    private List<CrmStatisticCountRespVo> interviewList;

    @ApiModelProperty("电话跟进")
    private List<CrmStatisticCountRespVo> phoneList;

    @ApiModelProperty("社媒跟进")
    private List<CrmStatisticCountRespVo> socialMediaList;

    @ApiModelProperty("表格标题信息")
    private List<CrmFollowUpMethodStatisticTitleRespVo> titleList;

    @ApiModelProperty("用户信息")
    private List<CrmFollowUpMethodStatisticUserInfoRespVo> userInfoList;

    @ApiModelProperty("平均值信息")
    List<CrmFollowUpMethodStatisticTitleDataRespVo> avgDataList;

}
