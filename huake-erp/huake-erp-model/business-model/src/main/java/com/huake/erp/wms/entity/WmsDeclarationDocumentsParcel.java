package com.huake.erp.wms.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;


/**
 * @author jiangzc
 * @since 2024-12-25
 */
@Data
@ApiModel(description = "报关单证 包装信息")
@TableName("wms_declaration_documents_parcel")
public class WmsDeclarationDocumentsParcel implements Serializable {


    @Serial
    private static final long serialVersionUID = -7111870865041350738L;

    @TableId(value = "parcel_id", type = IdType.ASSIGN_ID)
    @ApiModelProperty("主键id")
    private Long parcelId;

    @ApiModelProperty("包裹组id")
    private Long parcelGroupId;

    @ApiModelProperty("包裹编码")
    private String parcelCode;

}
