package com.huake.erp.hr.vo.resp.recruit;

import com.huake.erp.hr.entity.recruit.RecruitOfferLetter;
import com.huake.erp.hr.entity.recruit.RecruitTalentFile;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * 人才档案详情响应实体类
 *
 * @author yuan.y
 * @version 1.0
 * @since 2025-02-26
 */
@Getter
@Setter
@ToString
@ApiModel("人才档案详情响应实体类")
public class RecruitTalentFileBaseRespVo implements Serializable {
    @Serial
    private static final long serialVersionUID = 2957602629431405531L;

    @ApiModelProperty("人才档案基本信息")
    private RecruitTalentFile recruitTalentFile;

    @ApiModelProperty("档案标签")
    private List<RecruitLabelRespVo> labelRespVo;

    @ApiModelProperty("offer信息")
    private List<RecruitOfferLetter> offerLetters;

}
