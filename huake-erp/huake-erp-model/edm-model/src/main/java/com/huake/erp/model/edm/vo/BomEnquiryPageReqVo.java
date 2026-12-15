package com.huake.erp.model.edm.vo;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.huake.erp.model.base.vo.PageVO;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.util.Date;
import java.util.List;

/**
 * @author jiangzc
 * @since 2024-09-27
 */
@Getter
@Setter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@ApiModel(value = "BomEnquiryPageVo", description = "询盘管理分页查询 对象")
public class BomEnquiryPageReqVo extends PageVO {

    @Serial
    private static final long serialVersionUID = -6825064178643051695L;

    @ApiModelProperty("创建时间开始 格式 yyyy-MM-dd")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date createTimeStart;

    @ApiModelProperty("创建时间结束 格式 yyyy-MM-dd")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date createTimeEnd;

    @ApiModelProperty(value = "创建时间排序标记", notes = "0:降序，1:升序")
    private Integer createTimeSortMark;

    @ApiModelProperty(value = "跟进状态")
    private List<Integer> enquiryStatusList;

    @ApiModelProperty(value = "国家")
    private List<Long> customerSourceList;

    @ApiModelProperty(value = "客户来源")
    private List<Long> countryIdList;

    @ApiModelProperty
    private Long loginUserId;

    @ApiModelProperty
    private Boolean isHandover;
}
