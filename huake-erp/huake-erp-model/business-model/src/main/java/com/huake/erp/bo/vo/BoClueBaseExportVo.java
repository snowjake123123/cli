package com.huake.erp.bo.vo;

import cn.hutool.core.bean.BeanUtil;
import com.alibaba.excel.annotation.ExcelIgnore;
import com.alibaba.excel.annotation.ExcelProperty;
import com.baomidou.mybatisplus.annotation.TableId;
import com.huake.erp.bo.dto.BoClueBaseDto;
import com.huake.erp.bo.entity.BoClueBase;
import com.huake.erp.model.base.annotation.EditModel;
import com.huake.erp.model.base.annotation.FieldName;
import com.huake.erp.model.base.enums.PlateNameEnum;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;
import lombok.experimental.Accessors;

import java.io.Serializable;

/**
 * @Author: rex
 * @Description: Vo
 * @Date: 2025-03-05
 */
@ApiModel("商机线索base Export Vo")
@Setter
@Getter
@ToString(callSuper = true)
@Accessors(chain = true)
@EditModel
public class BoClueBaseExportVo implements Serializable {

    /**
     * 线索主键id
     */
    @TableId
    @ApiModelProperty(name = "clueId", value = "线索主键id")
    @ExcelIgnore
    private Long clueId;

    /**
     * 联系人id
     */
    @ApiModelProperty(name = "contactId", value = "联系人id")
    @ExcelIgnore
    private Long contactId;

    /**
     * 联系人名称
     */
    @ApiModelProperty(name = "contactName", value = "联系人名称")
    @ExcelProperty(index = 0)
    private String contactName;

    /**
     * 联系电话
     */
    @ApiModelProperty(name = "phone", value = "联系电话")
    @ExcelProperty(index = 1)
    private String phone;

    /**
     * 邮箱
     */
    @ApiModelProperty(name = "email", value = "邮箱")
    @ExcelProperty(index = 2)
    private String email;

    /**
     * WhatsApp账号
     */
    @ApiModelProperty(value = "WhatsApp账号")
    @FieldName(value = "Whatsapp", plateName = PlateNameEnum.CONTACT)
    @ExcelProperty(index = 3)
    private String whatapps;

    @FieldName(value = "TradeManager", plateName = PlateNameEnum.CONTACT)
    @ApiModelProperty(value = "TradeManager")
    @ExcelProperty(index = 4)
    private String tradeManager;

    /**
     * 微信号
     */
    @ApiModelProperty(value = "微信号")
    @FieldName(value = "微信", plateName = PlateNameEnum.CONTACT)
    @ExcelProperty(index = 5)
    private String wechat;

    /**
     * 钉钉
     */
    @ApiModelProperty(value = "钉钉")
    @FieldName(value = "钉钉", plateName = PlateNameEnum.CONTACT)
    @ExcelProperty(index = 6)
    private String dingTalk;

    /**
     * QQ号
     */
    @ApiModelProperty(value = "QQ号")
    @FieldName(value = "QQ", plateName = PlateNameEnum.CONTACT)
    @ExcelProperty(index = 7)
    private String qq;

    @ApiModelProperty(value = "Skype")
    @FieldName(value = "Skype", plateName = PlateNameEnum.CONTACT)
    @ExcelProperty(index = 8)
    private String skype;

    @ApiModelProperty(value = "阿里千牛")
    @FieldName(value = "阿里千牛", plateName = PlateNameEnum.CONTACT)
    @ExcelProperty(index = 9)
    private String alibabaQianNiu;

    @ApiModelProperty(value = "抖音")
    @FieldName(value = "抖音", plateName = PlateNameEnum.CONTACT)
    @ExcelProperty(index = 10)
    private String douYin;


    @ApiModelProperty(value = "Facebook")
    @FieldName(value = "Facebook", plateName = PlateNameEnum.CONTACT)
    @ExcelProperty(index = 11)
    private String facebook;

    @ApiModelProperty(value = "TikTok")
    @FieldName(value = "TikTok", plateName = PlateNameEnum.CONTACT)
    @ExcelProperty(index = 12)
    private String tikTok;

    @FieldName(value = "Linkedin", plateName = PlateNameEnum.CONTACT)
    @ExcelProperty(index = 13)
    @ApiModelProperty(value = "Linkedin")
    private String linkedin;

    @FieldName(value = "Twitter", plateName = PlateNameEnum.CONTACT)
    @ExcelProperty(index = 14)
    @ApiModelProperty(value = "Twitter")
    private String twitter;

    @ApiModelProperty(value = "Pinterest")
    @FieldName(value = "Pinterest", plateName = PlateNameEnum.CONTACT)
    @ExcelProperty(index = 15)
    private String pinterest;

    @ApiModelProperty(value = "Instagram")
    @FieldName(value = "Instagram", plateName = PlateNameEnum.CONTACT)
    @ExcelProperty(index = 16)
    private String instagram;

    @ApiModelProperty(value = "youTobe")
    @FieldName(value = "youTobe", plateName = PlateNameEnum.CONTACT)
    @ExcelProperty(index = 17)
    private String youTobe;


    /**
     * entity 转 vo
     *
     * @param entity
     * @return vo
     */
    public static BoClueBaseExportVo fromEntity(BoClueBase entity) {
        BoClueBaseExportVo vo = new BoClueBaseExportVo();
        BeanUtil.copyProperties(entity, vo);
        return vo;
    }

    public BoClueBaseDto toDto() {
        BoClueBaseDto dto = new BoClueBaseDto();
        BeanUtil.copyProperties(this, dto);
        return dto;
    }
}
