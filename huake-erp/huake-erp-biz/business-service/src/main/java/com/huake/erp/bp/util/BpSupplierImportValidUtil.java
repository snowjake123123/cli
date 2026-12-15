package com.huake.erp.bp.util;

import com.huake.erp.bp.vo.req.BpSupplierArchivesBaseData;
import com.huake.erp.common.tools.util.ExcelImportValidUtil;
import com.huake.erp.model.base.response.BaseResult;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;

/**
 * @author yuan.y
 * @version 1.0
 * @since 2023-09-27
 */
@Component
public class BpSupplierImportValidUtil extends ExcelImportValidUtil<BpSupplierArchivesBaseData> {

    @Resource
    private BpDynamicCheckUtil dynamicCheckUtil;

    @Override
    public BaseResult<Object> valid(BpSupplierArchivesBaseData data) {
        return BaseResult.ofSuccess();
    }
//
//    /**
//     * 校验长度
//     */
//    public void checkLength(BpSupplierArchivesBaseData i,
//                            List<ImportResult> results,
//                            ImportValidatorResult importValidatorResult) {
//        // 供货商简称
//        validLength(i.getSupplierCode(), "供货商编码", LENGTH_64, results, importValidatorResult);
//        // 供货商简称
//        validLength(i.getSupplierName(), "供货商名称", LENGTH_64, results, importValidatorResult);
//        // 供货商简称
//        validLength(i.getSupplierShortName(), "供货商简称", LENGTH_255, results, importValidatorResult);
//        // 供货商分类
//        validLength(i.getCategoryName(), "供货商分类", LENGTH_255, results, importValidatorResult);
//        // 供货商等级
//        validLength(i.getLevelName(), "供货商等级", LENGTH_10, results, importValidatorResult);
//        // 创建人
//        validLength(i.getCreateName(), "创建人", LENGTH_64, results, importValidatorResult);
//        // 国家
//        validLength(i.getCountryName(), "国家", LENGTH_50, results, importValidatorResult);
//        // 省/洲
//        validLength(i.getProvinceName(), "省/洲", LENGTH_255, results, importValidatorResult);
//        // 城市
//        validLength(i.getCityName(), "城市", LENGTH_255, results, importValidatorResult);
//        // 经营地址
//        validLength(i.getBusinessAddress(), "经营地址", LENGTH_255, results, importValidatorResult);
//        // 生产地址
//        validLength(i.getProductionAddress(), "生产地址", LENGTH_255, results, importValidatorResult);
//        // 邮政编码
//        validLength(i.getPostCode(), "邮政编码", LENGTH_32, results, importValidatorResult);
//        // 公司网址
//        validLength(i.getSupplierWebsite(), "公司网址", LENGTH_255, results, importValidatorResult);
//        // 公司总机
//        validLength(i.getTelephone(), "公司总机", LENGTH_32, results, importValidatorResult);
//        // 统一社会信用代码
//        validLength(i.getCertificatesNo(), "统一社会信用代码", LENGTH_64, results, importValidatorResult);
//        // 法人代表
//        validLength(i.getLegalPerson(), "法人代表", LENGTH_64, results, importValidatorResult);
//        // 联系人姓名
//        validLength(i.getContactName(), "联系人姓名", LENGTH_64, results, importValidatorResult);
//        // 联系人电话
//        validLength(i.getContactTelephone(), "联系人电话", LENGTH_50, results, importValidatorResult);
//        // 联系人邮箱
//        validLength(i.getCommonMail(), "联系人邮箱", LENGTH_255, results, importValidatorResult);
//    }
//
//    /**
//     * 长度校验
//     *
//     * @param value   参数值
//     * @param colName 列名
//     * @param length  长度
//     */
//    protected void validLength(String value, String colName, Integer length, List<ImportResult> results,
//                                             ImportValidatorResult importValidatorResult) {
//        if (CharSequenceUtil.isNotEmpty(value)
//                && value.length() > length) {
//            results.add(ImportResult.error(colName + "长度超出，限制" + length + "！"));
//            importValidatorResult.setState(ImportResultTypeEnum.ERROR.getValue());
//        }
//    }
//
//    private void validSex(BpSupplierArchivesBaseData data, StringBuilder msg) {
//        if (ObjectUtil.isNotNull(data.getSex())) {
//            dynamicCheckUtil.verifyLength(data.getSex(), "性别", LENGTH_10, msg);
//            if (GenderTypeEnum.MAN.getDesc().equals(data.getSex())) {
//                data.setSex(GenderTypeEnum.MAN.getVal().toString());
//            }
//            if (GenderTypeEnum.WOMAN.getDesc().equals(data.getSex())) {
//                data.setSex(GenderTypeEnum.WOMAN.getVal().toString());
//            }
//            if (GenderTypeEnum.UN_KNOW.getDesc().equals(data.getSex())) {
//                data.setSex(GenderTypeEnum.UN_KNOW.getVal().toString());
//            }
//        } else {
//            data.setSex(GenderTypeEnum.MAN.getVal().toString());
//        }
//    }
//
//    /**
//     * 校验必填字段
//     *
//     * @param data 导入数据
//     * @param msg  错误信息
//     */
//    private void verifyRequired(BpSupplierArchivesBaseData data, StringBuilder msg) {
//        // 供货商编码
//        dynamicCheckUtil.validStr(data.getSupplierCode(), "供货商编码", LENGTH_64, msg);
//        // 供货商名称
//        dynamicCheckUtil.validStr(data.getSupplierName(), "供货商名称", LENGTH_100, msg);
//        // 供货商分管人
//        dynamicCheckUtil.validStr(data.getChargeUserName(), "分管人", LENGTH_500, msg);
//        // 供货商分类
//        dynamicCheckUtil.validStr(data.getCategoryName(), "供货商分类", LENGTH_500, msg);
//        // 供货商等级
//        if (dynamicCheckUtil.validStr(data.getLevelName(), "供货商等级", LENGTH_4, msg)) {
//            validCarrierLvl(data, msg);
//        }
//        // 创建人
//        dynamicCheckUtil.validStr(data.getCreateName(), "创建人", LENGTH_64, msg);
//        // 创建日期
//        dynamicCheckUtil.validStr(data.getCreateTimeStr(), "创建日期", LENGTH_20, msg);
//        // 国家
//        dynamicCheckUtil.validStr(data.getCountryName(), "国家", LENGTH_30, msg);
//        // 省/州
//        dynamicCheckUtil.validStr(data.getProvinceName(), "省/州", LENGTH_30, msg);
//        // 成立日期
//        dynamicCheckUtil.validStr(data.getEstablishDateStr(), "成立日期", LENGTH_20, msg);
//        // 日期格式化
//        SimpleDateFormat sdf = new SimpleDateFormat("yyyy/MM/dd");
//        // 创建日期格式化，如果格式不正确，替换成系统当前时间
//        try {
//            Date createTime = sdf.parse(data.getCreateTimeStr());
//            data.setCreateTime(createTime);
//        } catch (ParseException e) {
//            data.setCreateTime(new Date());
//        }
//        // 成立日期格式化，如果格式不正确，替换成系统当前时间
//        try {
//            Date establishDate = sdf.parse(data.getEstablishDateStr());
//            data.setEstablishDate(establishDate);
//        } catch (ParseException e) {
//            data.setEstablishDate(new Date());
//        }
//        // 联系人姓名
//        dynamicCheckUtil.validStr(data.getContactName(), "联系人姓名", LENGTH_20, msg);
//        // 联系人姓名
//        dynamicCheckUtil.validStr(data.getContactTelephone(), "联系人电话", LENGTH_20, msg);
//    }
//
//    /**
//     * 校验等级
//     *
//     * @param data 导入数据
//     * @param msg  错误信息
//     */
//    private void validCarrierLvl(BpSupplierArchivesBaseData data, StringBuilder msg) {
//        BpLevelTypeEnum lvlTypeEnum = BpLevelTypeEnum.parseDesc(data.getLevelName());
//        if (ObjectUtil.isNotNull(lvlTypeEnum)) {
//            switch (lvlTypeEnum) {
//                // 一星客户
//                case ONE_STAR -> data.setLevelName(BpLevelTypeEnum.ONE_STAR.getVal().toString());
//                // 二星客户
//                case TWO_STAR -> data.setLevelName(BpLevelTypeEnum.TWO_STAR.getVal().toString());
//                // 三星客户
//                case THREE_STAR -> data.setLevelName(BpLevelTypeEnum.THREE_STAR.getVal().toString());
//                // 四星客户
//                case FOUR_STAR -> data.setLevelName(BpLevelTypeEnum.FOUR_STAR.getVal().toString());
//                // 五星客户
//                case FIVE_STAR -> data.setLevelName(BpLevelTypeEnum.FIVE_STAR.getVal().toString());
//                // 等级数据不合法
//                default -> msg.append(BpErrorCode.BP_IMPORT_DATA_LEVEL_FAULT.getMessage());
//            }
//        } else {
//            msg.append(BpErrorCode.BP_IMPORT_DATA_LEVEL_FAULT.getMessage());
//        }
//    }

}
