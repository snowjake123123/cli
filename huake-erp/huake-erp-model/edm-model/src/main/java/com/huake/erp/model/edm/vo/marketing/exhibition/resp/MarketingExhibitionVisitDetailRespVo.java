package com.huake.erp.model.edm.vo.marketing.exhibition.resp;

import com.huake.erp.model.system.vo.resp.BizFileResp;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.util.List;

/**
 * 拜访记录详情返参。
 *
 * @author sunxk
 */
@Data
@EqualsAndHashCode(callSuper = true)
@ApiModel("拜访记录详情返参")
public class MarketingExhibitionVisitDetailRespVo extends MarketingExhibitionVisitPageRespVo {

    @ApiModelProperty("公司网址")
    private String companyWebsite;

    @ApiModelProperty("公司类型 58客户、59供货商、60承运商、61服务商")
    private Integer companyType;

    @ApiModelProperty("公司地址")
    private String companyAddress;

    @ApiModelProperty("跟进类型")
    private String followType;

    @ApiModelProperty("跟进内容")
    private String followContent;

    @ApiModelProperty("现场照片列表，最多6张（含完整文件信息）")
    private List<BizFileResp> scenePhotoFileList;

    @ApiModelProperty("联系人")
    private List<MarketingExhibitionVisitContactRespVo> contactList;
}
