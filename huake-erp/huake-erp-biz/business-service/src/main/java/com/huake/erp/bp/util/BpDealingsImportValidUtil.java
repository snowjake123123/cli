package com.huake.erp.bp.util;

import cn.hutool.core.text.CharSequenceUtil;
import cn.hutool.core.util.ObjectUtil;
import com.huake.erp.bp.enums.BpLevelTypeEnum;
import com.huake.erp.bp.vo.req.BpDealingsArchivesData;
import com.huake.erp.common.tools.util.ExcelImportValidUtil;
import com.huake.erp.model.base.msg.BpErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;
import java.text.SimpleDateFormat;
import java.util.Date;

/**
 * 服务商导入校验工具类
 *
 * @author yuan.y
 * @version 1.0
 * @since 2023-10-05
 */
@Component
public class BpDealingsImportValidUtil extends ExcelImportValidUtil<BpDealingsArchivesData> {

    @Resource
    private BpDynamicCheckUtil dynamicCheckUtil;

    @Override
    public BaseResult<Object> valid(BpDealingsArchivesData data) {
        return validRequired(data);
    }

    /**
     * 导入校验规则
     *
     * @param data 导入数据
     * @return 是否成功
     */
    private BaseResult<Object> validRequired(BpDealingsArchivesData data) {
        if (ObjectUtil.isNull(data)) {
            return BaseResult.ofFail(BpErrorCode.BP_IMPORT_DATA_ABNORMAL);
        }
        StringBuilder msg = new StringBuilder();
        // 校验必填
        verifyRequired(data, msg);
        // 校验非必填
        verifyOptional(data, msg);

        return msg.isEmpty() ? BaseResult.ofSuccess() : BaseResult.importFail(msg.toString());
    }

    /**
     * 校验非必填
     *
     * @param data 导入数据
     * @param msg  错误信息
     */
    private void verifyOptional(BpDealingsArchivesData data, StringBuilder msg) {
        // 服务商编码
        dynamicCheckUtil.verifyLength(data.getDealingsCode(), "服务商编码", LENGTH_50, msg);
        // 供货商简称
        dynamicCheckUtil.verifyLength(data.getDealingsShortName(), "服务商简称", LENGTH_20, msg);
        // 城市
        dynamicCheckUtil.verifyLength(data.getCityName(), "城市", LENGTH_10, msg);
        // 经营地址
        dynamicCheckUtil.verifyLength(data.getBusinessAddress(), "经营地址", LENGTH_100, msg);
        // 邮政编码
        dynamicCheckUtil.verifyLength(data.getPostCode(), "邮政编码", LENGTH_20, msg);
        // 公司网址
        dynamicCheckUtil.verifyLength(data.getDealingsWebsite(), "公司网址", LENGTH_100, msg);
        // 法人代表
        dynamicCheckUtil.verifyLength(data.getLegalPerson(), "法人代表", LENGTH_20, msg);
        // 统一社会信用代码
        dynamicCheckUtil.verifyLength(data.getCertificatesNo(), "统一社会信用代码", LENGTH_20, msg);
        // 注册资本
        dynamicCheckUtil.verifyLength(data.getRegisteredCapital(), "注册资本", LENGTH_10, msg);
        // 经营范围
        dynamicCheckUtil.verifyLength(data.getBusinessScope(), "经营范围", LENGTH_100, msg);
    }

    private void verifyRequired(BpDealingsArchivesData data, StringBuilder msg) {
        // 服务商名称
        dynamicCheckUtil.validStr(data.getDealingsName(), "服务商名称", LENGTH_50, msg);
        // 分管人
        dynamicCheckUtil.validStr(data.getChargeUserCode(), "分管人", LENGTH_100, msg);
        // 服务商分类
        dynamicCheckUtil.validStr(data.getCategoryCode(), "服务商分类", LENGTH_100, msg);
        // 服务商等级
        if (dynamicCheckUtil.validStr(data.getLevelName(), "服务商等级", LENGTH_4, msg)) {
            validDealingsLvl(data, msg);
        }
        // 创建人
        dynamicCheckUtil.validStr(data.getCreateCode(), "创建人", LENGTH_100, msg);
        // 创建日期
        dynamicCheckUtil.validStr(data.getFormatCreateTime(), "创建日期", LENGTH_20, msg);
        // 地理区域
        dynamicCheckUtil.validStr(data.getRegion(), "地理区域", LENGTH_10, msg);
        // 国家
        dynamicCheckUtil.validStr(data.getCountryName(), "国家", LENGTH_20, msg);
        // 省/州
        dynamicCheckUtil.validStr(data.getProvinceName(), "省/州", LENGTH_20, msg);
        // 成立日期
        dynamicCheckUtil.validStr(data.getFormatEstablishDate(), "成立日期", LENGTH_20, msg);
        // 校验日期格式
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy/MM/dd");
        try {
            Date createTime = sdf.parse(data.getFormatCreateTime());
            data.setCreateTime(createTime);
            Date establishDate = sdf.parse(data.getFormatEstablishDate());
            data.setEstablishDate(establishDate);
        } catch (Exception e) {
            if (CharSequenceUtil.isNotBlank(msg)) {
                msg.append(";");
            }
            msg.append("日期格式有误！");
        }
    }

    /**
     * 校验等级
     *
     * @param data 导入数据
     * @param msg  错误信息
     */
    private void validDealingsLvl(BpDealingsArchivesData data, StringBuilder msg) {
        BpLevelTypeEnum lvlTypeEnum = BpLevelTypeEnum.parseDesc(data.getLevelName());
        if (ObjectUtil.isNotNull(lvlTypeEnum)) {
            switch (lvlTypeEnum) {
                // 一星客户
                case ONE_STAR -> data.setLevelName(BpLevelTypeEnum.ONE_STAR.getVal().toString());
                // 二星客户
                case TWO_STAR -> data.setLevelName(BpLevelTypeEnum.TWO_STAR.getVal().toString());
                // 三星客户
                case THREE_STAR -> data.setLevelName(BpLevelTypeEnum.THREE_STAR.getVal().toString());
                // 四星客户
                case FOUR_STAR -> data.setLevelName(BpLevelTypeEnum.FOUR_STAR.getVal().toString());
                // 五星客户
                case FIVE_STAR -> data.setLevelName(BpLevelTypeEnum.FIVE_STAR.getVal().toString());
                // 等级数据不合法
                default -> msg.append(BpErrorCode.BP_IMPORT_DATA_LEVEL_FAULT.getMessage());
            }
        } else {
            msg.append(BpErrorCode.BP_IMPORT_DATA_LEVEL_FAULT.getMessage());
        }
    }

}
