package com.huake.erp.model.edm.vo.marketing.exhibition.resp;

import cn.hutool.core.collection.CollUtil;
import com.huake.erp.model.system.entity.ContactTypeFiledValue;
import com.huake.erp.model.system.vo.resp.BizFileResp;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.util.Date;
import java.util.List;

/**
 * 拜访联系人返参。
 *
 * @author sunxk
 */
@Data
@ApiModel("拜访联系人返参")
public class MarketingExhibitionVisitContactRespVo {

    @ApiModelProperty("联系人ID")
    private Long id;

    @ApiModelProperty("联系人姓名")
    private String contactName;

    @ApiModelProperty("性别")
    private Integer gender;

    @ApiModelProperty("职务")
    private String positionName;

    @ApiModelProperty("出生日期")
    private Date birthDate;

    @ApiModelProperty("日历类型")
    private String calendarType;

    @ApiModelProperty("客户来源")
    private String customerSource;

    @ApiModelProperty("星级标签")
    private String starLevel;

    @ApiModelProperty("固定座机")
    private String telephone;

    @ApiModelProperty("联系电话")
    private String mobile;

    @ApiModelProperty("工作电话")
    private String workPhone;

    @ApiModelProperty("联系邮箱")
    private String email;

    @ApiModelProperty("主联系人")
    private Integer primaryFlag;

    @ApiModelProperty("排序")
    private Integer sort;

    @ApiModelProperty("名片文件信息")
    private BizFileResp cardFile;

    @ApiModelProperty("更多联系方式")
    private List<ContactTypeFiledValue> contactTypeList = CollUtil.newArrayList();
}
