package com.huake.erp.crm.vo.req;

import com.huake.erp.crm.annotation.CustomerId;
import com.huake.erp.crm.entity.CrmChargeUser;
import com.huake.erp.crm.entity.CrmCustomerTag;
import com.huake.erp.model.base.annotation.EditModel;
import com.huake.erp.model.base.annotation.FieldName;
import com.huake.erp.model.base.enums.PlateNameEnum;
import com.huake.erp.model.base.validation.UpdateGroup;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;
import org.hibernate.validator.constraints.Range;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import javax.validation.constraints.Size;
import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * 客户基本信息添加
 *
 * @author heyangyang
 * @since 2022-11-30
 */
@Getter
@Setter
@ToString
@ApiModel(value = "CrmCustomerBaseVo", description = "客户基本信息表新增实体类")
@EditModel
public class CrmCustomerBaseVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1618621073233925778L;

    /**
     * 客户id
     */
    @ApiModelProperty("客户id 修改时必传 新增时不传数据")
    @NotNull(groups = {UpdateGroup.class}, message = "{NotNull.CrmCustomerBaseVo.customerId}")
    @CustomerId
    private Long customerId;

    /**
     * 客户编码
     */
    @ApiModelProperty("客户编码 无需传递")
    private String customerCode;

    /**
     * 客户名称
     */
    @ApiModelProperty("客户名称必填")
    @Size(max = 256, message = "{Size.CrmCustomerBaseVo.customerName}")
    @NotBlank(message = "{NotBlank.CrmCustomerBaseVo.customerName}")
    private String customerName;

    /**
     * 客户简称
     */
    @ApiModelProperty("客户简称")
    @Size(max = 256, message = "{Size.CrmCustomerBaseVo.customerShortName}")
    private String customerShortName;

    /**
     * 成交状态(字典值 sys_dict_data)
     */
    @ApiModelProperty("成交状态必填 取值接口：/dict/data/type/crm_deal_status")
    @NotBlank(message = "{NotBlank.CrmCustomerBaseVo.dealStatus}")
    @Size(max = 128, message = "{Size.CrmCustomerBaseVo.dealStatus}")
    private String dealStatus;

    /**
     * 辅助资料
     */
    @ApiModelProperty("跟进状态 辅助资料")
    private Long traceStatus;

    /**
     * 辅助资料
     */
    @ApiModelProperty("跟进状态 辅助资料")
    @Size(max = 128, message = "{Size.CrmCustomerBaseVo.traceStatusName}")
    @FieldName(value = "跟进状态", plateName = PlateNameEnum.BASE)
    private String traceStatusName;

    /**
     * 客户等级 1、一级 2、二级 3、三级 4、四级 5、5级
     */
    @ApiModelProperty("客户等级 1-5 分别代表1-5级")
    @NotNull(message = "{NotNull.CrmCustomerBaseVo.customerLevel}")
    @Range(min = 1, max = 5, message = "{Range.CrmCustomerBaseVo.customerLevel}")
    private Integer customerLevel;

    /**
     * 客户类型(字典值 sys_dict_data)
     */
    @ApiModelProperty("客户类型必填 取值接口：/dict/data/type/crm_customer_type")
    @Size(max = 128, message = "{Size.CrmCustomerBaseVo.customerType}")
    private String customerType;

    /**
     * 业务类型
     */
    @ApiModelProperty("业务类型必填 先不输入值，后期需要提供接口")
    private Long businessType;

    /**
     * 分管人信息
     */
    @ApiModelProperty("分管人信息 根据之前的获取用户接口获取即可")
    private List<CrmChargeUser> chargeUsers;

    @ApiModelProperty(value = "来源：0 新增 1 导入", hidden = true)
    private Integer source;
    /**
     * 客户来源
     */
    @ApiModelProperty("客户来源")
    @FieldName(value = "客户来源", plateName = PlateNameEnum.DETAIL)
    private String customerSourceName;

    /**
     * 客户来源类型
     */
    @ApiModelProperty("客户来源类型")
    @FieldName(value = "客户来源类型", plateName = PlateNameEnum.DETAIL)
    private String customerSourceType;

    /**
     * 客户类型(字典值 sys_dict_data)
     */
    @ApiModelProperty("客户类型 取接口匹配值")
    @FieldName(value = "客户类型", plateName = PlateNameEnum.DETAIL)
    private String customerTypeName;
    /**
     * 业务类型
     */
    @ApiModelProperty("业务类型")
    private String businessTypeName;

    /**
     * 星级标签Code(字典值 sys_dict_data)
     */
    @ApiModelProperty("星级标签Code")
    private Integer starLevel;

    @ApiModelProperty("星级标签名称")
    @FieldName(value = "星级标签", plateName = PlateNameEnum.DETAIL)
    private String starLevelName;
    /**
     * 客户标签集合
     */
    @ApiModelProperty("客户标签集合")
    private List<CrmCustomerTag> customerTags;

    @ApiModelProperty("跟单员id")
    private Long followerId;
}
