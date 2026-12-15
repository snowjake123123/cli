package com.huake.erp.bp.util;

import cn.hutool.core.util.ObjectUtil;
import com.huake.erp.bp.enums.BpLevelTypeEnum;
import com.huake.erp.bp.vo.req.BpRebeeSupplierArchivesBaseData;
import com.huake.erp.common.tools.util.ExcelImportValidUtil;
import com.huake.erp.model.base.enums.GenderTypeEnum;
import com.huake.erp.model.base.response.BaseResult;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;

/**
 * @author yuan.y
 * @version 1.0
 * @since 2023-09-27
 */
@Component
public class BpRebeeSupplierImportValidUtil extends ExcelImportValidUtil<BpRebeeSupplierArchivesBaseData> {

    @Resource
    private BpDynamicCheckUtil dynamicCheckUtil;

    @Override
    public BaseResult<Object> valid(BpRebeeSupplierArchivesBaseData data) {
        return BaseResult.ofSuccess();
    }


    /**
     * 校验非必填
     *
     * @param data 导入数据
     * @param msg  错误信息
     */
    private void verifyOptional(BpRebeeSupplierArchivesBaseData data, StringBuilder msg) {
        // 供货商名称
        dynamicCheckUtil.verifyLength(data.getSupplierName(), "供应商名称", LENGTH_32, msg);
        // 供货商编码
        dynamicCheckUtil.verifyLength(data.getSupplierCode(), "供应商编码", LENGTH_64, msg);
        // 供货商简称
        dynamicCheckUtil.verifyLength(data.getSupplierShortName(), "简称", LENGTH_255, msg);
        // 经营地址
        dynamicCheckUtil.verifyLength(data.getBusinessAddress(), "供应商地址", LENGTH_255, msg);
        // 生产地址
        dynamicCheckUtil.verifyLength(data.getProductionAddress(), "生产地址", LENGTH_255, msg);
        // 邮政编码
        dynamicCheckUtil.verifyLength(data.getPostCode(), "邮编", LENGTH_32, msg);
        // 公司网址
        dynamicCheckUtil.verifyLength(data.getSupplierWebsite(), "供应商网站", LENGTH_255, msg);
        // 公司总机
        dynamicCheckUtil.verifyLength(data.getTelephone(), "供应商电话", LENGTH_32, msg);
        // 统一社会信用代码
        dynamicCheckUtil.verifyLength(data.getCertificatesNo(), "供应商登记号", LENGTH_64, msg);
        // 法人代表
        dynamicCheckUtil.verifyLength(data.getLegalPerson(), "企业法人", LENGTH_64, msg);
        // 公司简介
        dynamicCheckUtil.verifyLength(data.getCompanyProfile(), "备注", LENGTH_500, msg);
        // 关注产品
        dynamicCheckUtil.verifyLength(data.getMainProduct(), "主营产品", LENGTH_255, msg);
        // 供货商等级
        validSupplierLvl(data);
        // 地理区域
        dynamicCheckUtil.verifyLength(data.getRegion(), "区域", LENGTH_64, msg);
        // 联系人
        dynamicCheckUtil.verifyLength(data.getContactName(), "联系人姓名", LENGTH_64, msg);
        // 性别
        validSex(data);
        // 是否默认
        validDefault(data);
        // 座机
        dynamicCheckUtil.verifyLength(data.getContactTelephone(), "联系人电话", LENGTH_20, msg);
        // 联系电话
        dynamicCheckUtil.verifyLength(data.getPhone(), "联系人手机", LENGTH_20, msg);
        // 邮箱
        dynamicCheckUtil.verifyLength(data.getCommonMail(), "邮箱", LENGTH_64, msg);
        // QQ
        dynamicCheckUtil.verifyLength(data.getQq(), "QQ", LENGTH_20, msg);
        // TradeManager
        dynamicCheckUtil.verifyLength(data.getTradeManager(), "TradeManager", LENGTH_20, msg);
        // Skype
        dynamicCheckUtil.verifyLength(data.getSkype(), "Skype", LENGTH_20, msg);
    }

    private void validDefault(BpRebeeSupplierArchivesBaseData data) {
        if (ObjectUtil.isNotNull(data.getMinContact())) {
            if ("是".equals(data.getMinContact())) {
                data.setIsDefault(0);
            } else {
                data.setIsDefault(1);
            }
        }
    }

    /**
     * 校验供货商等级
     *
     * @param data 导入数据
     */
    private void validSupplierLvl(BpRebeeSupplierArchivesBaseData data) {
        if ("A级别".equals(data.getLevelName())) {
            data.setLevelName(BpLevelTypeEnum.FIVE_STAR.getVal().toString());
        } else if ("B级别".equals(data.getLevelName())) {
            data.setLevelName(BpLevelTypeEnum.FOUR_STAR.getVal().toString());
        } else if ("C级别".equals(data.getLevelName())) {
            data.setLevelName(BpLevelTypeEnum.THREE_STAR.getVal().toString());
        } else if ("D级别".equals(data.getLevelName())) {
            data.setLevelName(BpLevelTypeEnum.TWO_STAR.getVal().toString());
        }
    }

    private void validSex(BpRebeeSupplierArchivesBaseData data) {
        if (ObjectUtil.isNotNull(data.getSex())) {
            if (GenderTypeEnum.MAN.getDesc().equals(data.getSex())) {
                data.setSex(GenderTypeEnum.MAN.getVal().toString());
            } else if (GenderTypeEnum.WOMAN.getDesc().equals(data.getSex())) {
                data.setSex(GenderTypeEnum.WOMAN.getVal().toString());
            } else {
                data.setSex(GenderTypeEnum.UN_KNOW.getVal().toString());
            }
        } else {
            data.setSex(GenderTypeEnum.UN_KNOW.getVal().toString());
        }
    }

}
