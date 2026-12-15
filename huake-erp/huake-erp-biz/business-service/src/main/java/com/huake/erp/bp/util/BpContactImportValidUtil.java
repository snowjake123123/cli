package com.huake.erp.bp.util;

import cn.hutool.core.text.CharSequenceUtil;
import cn.hutool.core.util.ObjectUtil;
import com.huake.erp.bp.vo.req.BpArchivesContactData;
import com.huake.erp.common.tools.util.ExcelImportValidUtil;
import com.huake.erp.model.base.msg.BpErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;

/**
 * @author yuan.y
 * @version 1.0
 * @since 2023-10-11
 */
@Component
public class BpContactImportValidUtil extends ExcelImportValidUtil<BpArchivesContactData> {

    @Resource
    private BpDynamicCheckUtil dynamicCheckUtil;

    @Override
    public BaseResult<Object> valid(BpArchivesContactData data) {
        return validRequired(data);
    }

    /**
     * 导入校验联系人
     *
     * @param data 导入联系人数据
     * @return 是否合法
     */
    private BaseResult<Object> validRequired(BpArchivesContactData data) {
        if (ObjectUtil.isNull(data)) {
            return BaseResult.ofFail(BpErrorCode.BP_IMPORT_DATA_EMPTY);
        }
        StringBuilder msg = new StringBuilder();
        // 档案编码
        validStr(data.getArchivesCode(), "档案编码", LENGTH_20, msg);
        // 联系人
        validStr(data.getContactName(), "联系人姓名", LENGTH_10, msg);
        // 职务
        dynamicCheckUtil.verifyLength(data.getDuty(), "职务", LENGTH_10, msg);
        // 座机
        dynamicCheckUtil.verifyLength(data.getTelephone(), "座机", LENGTH_20, msg);
        // 联系电话
        dynamicCheckUtil.verifyLength(data.getPhone(), "联系电话", LENGTH_20, msg);
        // 备用电话
        dynamicCheckUtil.verifyLength(data.getAlternatePhone(), "备用电话", LENGTH_20, msg);
        // 邮箱
        dynamicCheckUtil.verifyLength(data.getCommonMail(), "邮箱", LENGTH_30, msg);
        // 微信
        dynamicCheckUtil.verifyLength(data.getWechat(), "微信", LENGTH_20, msg);
        // QQ
        dynamicCheckUtil.verifyLength(data.getQq(), "QQ", LENGTH_20, msg);
        // 钉钉
        dynamicCheckUtil.verifyLength(data.getDingTalk(), "钉钉", LENGTH_20, msg);
        // 校验至少有一条联系方式
        verifyContactType(data, msg);

        return msg.isEmpty() ? BaseResult.ofSuccess() : BaseResult.importFail(msg.toString());
    }

    private void verifyContactType(BpArchivesContactData data, StringBuilder msg) {
        boolean mark = !CharSequenceUtil.isNotBlank(data.getTelephone());
        if (CharSequenceUtil.isNotBlank(data.getPhone())) {
            mark = false;
        }
        if (CharSequenceUtil.isNotBlank(data.getAlternatePhone())) {
            mark = false;
        }
        if (CharSequenceUtil.isNotBlank(data.getCommonMail())) {
            mark = false;
        }
        if (CharSequenceUtil.isNotBlank(data.getWechat())) {
            mark = false;
        }
        if (CharSequenceUtil.isNotBlank(data.getQq())) {
            mark = false;
        }
        if (CharSequenceUtil.isNotBlank(data.getDingTalk())) {
            mark = false;
        }
        if (mark) {
            msg.append("联系方式至少填一项");
        }
    }

    /**
     * 校验Str参数
     *
     * @param value      参数值
     * @param colName    列名
     * @param length     长度
     * @param strBuilder 信息
     * @return 信息
     */
    public boolean validStr(String value, String colName, Integer length, StringBuilder strBuilder) {
        BaseResult<Object> r1 = validEmpty(value, colName);
        BaseResult<Object> r2 = validLength(value, colName, length);
        if (!r1.isSuccess()) {
            strBuilder.append(r1.getMsg());
        }
        if (!r2.isSuccess()) {
            strBuilder.append(r2.getMsg());
        }
        return r1.isSuccess() && r2.isSuccess();
    }
}
