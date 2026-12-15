package com.huake.erp.hr.vo.req.recruit;

import com.huake.erp.hr.entity.recruit.RecruitTalentFile;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import javax.validation.Valid;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * @author yuan.y
 * @version 1.0
 * @since 2025-02-25
 */
@Getter
@Setter
@ToString
@ApiModel("人才管理")
public class RecruitTalentFileVo implements Serializable {
    @Serial
    private static final long serialVersionUID = 5113096455777636236L;

    @ApiModelProperty("人才管理基本信息")
    @Valid
    private RecruitTalentFile recruitTalentFile;

    @ApiModelProperty("档案标签")
    private List<Long> fileTags;

    @ApiModelProperty("简历信息")
    private List<Long> resumeIds;

}
