package com.huake.erp.model.edm.entity.umail;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;

/**
 * 邮件营销-客群共享关系 实体类
 *
 * @author lwk
 * @since 2025-03-16
 */
@Setter
@Getter
@ToString
@TableName("edm_umail_customer_group_share")
@ApiModel(value = "EdmUmailCustomerGroupShare", description = "邮件营销-客群共享关系")
public class EdmUmailCustomerGroupShare implements Serializable {

    @Serial
    private static final long serialVersionUID = -1982283279025085559L;

    @ApiModelProperty("主键")
    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    @ApiModelProperty("客群ID")
    private Long groupId;

    @ApiModelProperty("共享用户ID")
    private Long userId;
}
