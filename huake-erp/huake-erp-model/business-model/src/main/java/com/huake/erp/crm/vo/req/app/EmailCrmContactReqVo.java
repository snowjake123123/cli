package com.huake.erp.crm.vo.req.app;

import com.huake.erp.model.base.vo.PageVO;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;
import org.springframework.data.elasticsearch.annotations.Field;
import org.springframework.data.elasticsearch.annotations.FieldType;

import java.io.Serial;
import java.util.Date;
import java.util.List;

/**
 * 菜单下用户数量响应实体类
 *
 * @author yuan.y
 * @version 1.0
 * @since 2024-01-24
 */
@Getter
@Setter
@ToString(callSuper = true)
@ApiModel("菜单下用户数量响应实体类")
public class EmailCrmContactReqVo extends PageVO {
    @Serial
    private static final long serialVersionUID = 1178324130513144711L;

    @ApiModelProperty("菜单类型 0：私海全部，1：客户商机，2：新增，4：重点，5：公海池，6：静默客户，7：黑名单，8：公海全部")
    private Integer type;

    @ApiModelProperty("菜单类型 0：私海全部，1：客户商机，2：新增，4：重点，5：公海池，6：静默客户，7：黑名单，8：公海全部")
    private List<Integer> types;

    @ApiModelProperty("是否待跟进true 是 false 否")
    private Boolean isFollowedUp;

    @ApiModelProperty("成交状态 0：未成交，1：已成交")
    private Integer dealStatus;

    @ApiModelProperty("跟进状态 3：重点客户")
    private Integer traceStatus;

    @ApiModelProperty("客户状态：0:常规状态1:公海池2:客户池3:黑名单")
    private Integer customerStatus;

    @ApiModelProperty("客户状态：0:常规状态1:公海池2:客户池3:黑名单")
    private List<Integer> customerStatusList;

    @ApiModelProperty(value = "公海客户 客户分管人id", hidden = true)
    private List<Long> openPollChargeUserIdList;

    @ApiModelProperty(value = "公海客户 部门id", hidden = true)
    private List<Long> openPollDeptIdList;

    @ApiModelProperty("客户身份:0：新客户 1：老客户")
    private Integer customerIdentity;

    @ApiModelProperty("是否监管客户:0：非监管 1：监管")
    @Field(type = FieldType.Boolean)
    private Boolean hasSupervise;

    @ApiModelProperty(value = "新客户展示时间范围")
    private Date newCustomerDate;

}
