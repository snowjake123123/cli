package com.huake.erp.crm.vo.req;

import com.huake.erp.business.vo.req.RowIndex;
import com.huake.erp.crm.entity.CrmChargeUser;
import com.huake.erp.crm.vo.resp.CrmChargeUserVo;
import com.huake.erp.crm.vo.resp.CrmOpenPoolDeptRelationVo;
import com.huake.erp.model.base.annotation.EditModel;
import com.huake.erp.model.base.annotation.FieldName;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import javax.validation.constraints.Email;
import javax.validation.constraints.Size;
import java.io.Serial;
import java.io.Serializable;
import java.util.Date;
import java.util.List;

/**
 * 客户档案导入vo
 *
 * @author kimi
 * @since 2023-12-27
 **/
@Getter
@Setter
@ApiModel(description = "客户档案导入信息")
@EditModel
public class CrmCustomerSelfImportVo extends RowIndex implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;

    private Long customerId;

    @Size(max = 64, message = "{Size.CrmCustomerSelfImportVo.customerCode}")
    @FieldName(value = "客户编码")
    private String customerCode;

    @Size(max = 200, message = "{Size.CrmCustomerSelfImportVo.customerName}")
    private String customerName;

    @Size(max = 200, message = "{Size.CrmCustomerSelfImportVo.customerShortName}")
    private String customerShortName;

    @Size(max = 200, message = "{Size.CrmCustomerSelfImportVo.customerEnName}")
    private String customerEnName;


    private Integer customerStatus;

    /**
     * 跟进状态label
     */
    private String traceStatusName;

    /**
     * 跟进状态code
     */

    private String traceStatus;

    /**
     * 成交状态label
     */
    private String dealStatusText;

    /**
     * 成交状态code
     */

    private String dealStatus;

    /**
     * 分管人姓名
     */
    @Size(max = 512, message = "{Size.CrmCustomerSelfImportVo.chargeUserNames}")
    private String chargeUserNames;
    /**
     * 分管人
     */
    private List<CrmChargeUserVo> chargeUsers;

    @Size(max = 512, message = "{Size.CrmCustomerSelfImportVo.oldChargeUserName}")
    private String oldChargeUserName;
    /**
     * 原分管人
     */

    private CrmChargeUser oldChargeUser;

    @Size(max = 512, message = "{Size.CrmCustomerSelfImportVo.deptName}")
    private String deptName;

    private List<CrmOpenPoolDeptRelationVo> deptRelationVos;
    /**
     * 区域
     */
    @ApiModelProperty("区域Id")
    private Integer region;
    /**
     * 区域
     */
    @ApiModelProperty("区域名称")
    private String regionName;
    /**
     * 区域英文名称
     */
    @ApiModelProperty("区域英文名称")
    private String regionNameEn;
    /**
     * 所属国家
     */
    @ApiModelProperty("所属国家id")
    private Long countryId;
    /**
     * 所属国家
     */
    @Size(max = 50, message = "{Size.CrmCustomerSelfImportVo.countryName}")
    private String countryName;
    /**
     * 所属国家英文名称
     */
    private String countryNameEn;
    /**
     * 所属省份|所在州
     */
    @ApiModelProperty("所属省份|所在州 id")
    private Long provinceId;
    /**
     * 所属省份|所在州 名称
     */
    @Size(max = 255, message = "{Size.CrmCustomerSelfImportVo.provinceName}")
    private String provinceName;
    /**
     * 所属省份|所在州英文名称
     */
    @ApiModelProperty("所属省份|所在州英文名称")
    private String provinceNameEn;
    /**
     * 所在城市
     */
    @ApiModelProperty("所在城市id")
    private Long cityId;
    /**
     * 所在城市
     */
    @Size(max = 255, message = "{Size.CrmCustomerSelfImportVo.cityName}")
    private String cityName;
    /**
     * 所在城市英文名称
     */
    @ApiModelProperty("所在城市英文名称")
    private String cityNameEn;
    /**
     * 经营地址
     */
    @Size(max = 1000, message = "{Size.CrmCustomerSelfImportVo.businessAddress}")
    private String businessAddress;
    /**
     * 公司总机
     */
    @Size(max = 255, message = "{Size.CrmCustomerSelfImportVo.telephone}")
    private String telephone;

    @Size(max = 64, message = "{Size.CrmCustomerSelfImportVo.usciCode}")
    private String usciCode;

    /**
     * 证件类型
     */

    private Long certificatesType;
    /**
     * 证件号
     */

    private String certificatesNo;
    /**
     * 法人代表
     */
    @Size(max = 64, message = "{Size.CrmCustomerSelfImportVo.legalPerson}")
    private String legalPerson;
    /**
     * 邮政编码
     */
    @Size(max = 32, message = "{Size.CrmCustomerSelfImportVo.postCode}")
    private String postCode;

    /**
     * 公司网址
     */
    @Size(max = 128, message = "{Size.CrmCustomerSelfImportVo.website}")
    private String website;

    /**
     * 成立日期
     */
    private String establishDateStr;


    private Date establishDate;

    /**
     * 客户等级
     */
    @Size(max = 11, message = "{Size.CrmCustomerSelfImportVo.customerLevelName}")
    private String customerLevelName;
    /**
     * 客户等级
     */

    private Integer customerLevel;
    /**
     * 客户来源
     */
    @Size(max = 100, message = "{Size.CrmCustomerSelfImportVo.customerSourceName}")
    private String customerSourceName;


    private Long customerSource;
    /**
     * 客户类型(字典值 sys_dict_data)
     */
    @Size(max = 128, message = "{Size.CrmCustomerSelfImportVo.customerTypeName}")
    private String customerTypeName;

    /**
     * 客户类型(字典值 sys_dict_data)
     */

    private String customerType;

    /**
     * 业务类型(字典值 sys_dict_data)
     */
    @Size(max = 255, message = "{Size.CrmCustomerSelfImportVo.businessTypeName}")
    private String businessTypeName;

    /**
     * 经营范围
     */
    @Size(max = 1280, message = "{Size.CrmCustomerSelfImportVo.businessScope}")
    private String businessScope;

    /**
     * 客户备注
     */
    @Size(max = 1280, message = "{Size.CrmCustomerSelfImportVo.remarks}")
    private String remarks;

    /**
     * 关注产品(此处非具体产品) 多个逗号分隔
     */
    @Size(max = 512, message = "{Size.CrmCustomerSelfImportVo.focusProduct}")
    private String focusProduct;
    /**
     * 业务类型(字典值 sys_dict_data)
     */

    private Long businessType;

    @ApiModelProperty(value = "创建人Id", hidden = true)
    private Long createBy;

    /**
     * 创建人姓名
     */
    @Size(max = 255, message = "{Size.CrmCustomerSelfImportVo.createName}")
    private String createName;

    private String createTimeStr;


    private Date createTime;

    List<CrmCustomerContactSelfImportVo> contactImportVos;

    @Size(max = 64, message = "{Size.CrmCustomerSelfImportVo.contactName}")
    private String contactName;

    @ApiModelProperty("是否默认联系人")
    private Integer isDefault;

    @Size(max = 1, message = "{Size.CrmCustomerSelfImportVo.isDefaultName}")
    private String isDefaultName;

    /**
     * 联系人性别 0男1女2未知
     */
    @Size(max = 2, message = "{Size.CrmCustomerSelfImportVo.sexName}")
    private String sexName;
    /**
     * 联系人性别 0男1女2未知
     */

    private String sex;

    @Email(regexp = "^[a-zA-Z0-9_!#$%&'*+/=?`{|}~^.-]+@[a-zA-Z0-9.-]+$", message = "{Email.CrmCustomerSelfImportVo.commonMail}")
    @Size(max = 255, message = "{Size.CrmCustomerSelfImportVo.commonMail}")
    private String commonMail;

    @Size(max = 255, message = "{Size.CrmCustomerSelfImportVo.alternativeMail}")
    private String alternativeMail;

    @Size(max = 255, message = "{Size.CrmCustomerSelfImportVo.phone}")
    private String phone;

    @Size(max = 255, message = "{Size.CrmCustomerSelfImportVo.cellphone}")
    private String cellphone;

    @Size(max = 64, message = "{Size.CrmCustomerSelfImportVo.duty}")
    private String duty;

    @Size(max = 255, message = "{Size.CrmCustomerSelfImportVo.contactRemarks}")
    private String contactRemarks;

    /**
     * 是否需要分配
     */
    private Boolean isNeedAllot = false;

}
