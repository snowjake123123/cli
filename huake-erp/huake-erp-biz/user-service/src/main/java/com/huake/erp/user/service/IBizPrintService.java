package com.huake.erp.user.service;

import cn.hutool.core.collection.CollUtil;
import com.alibaba.fastjson2.JSONObject;
import com.google.common.collect.Maps;
import com.huake.erp.business.print.BizAttachmentVo;
import com.huake.erp.business.vo.resp.BizExcelPrintCodeAccountVo;
import com.huake.erp.model.base.model.PrintModel;
import com.huake.erp.model.base.vo.CheckPrintDataAttachmentVo;
import com.huake.erp.model.system.enums.AttachmentTypeEnum;
import com.huake.erp.model.system.vo.resp.BizFileResp;
import org.apache.commons.compress.utils.Lists;
import org.apache.commons.lang3.StringUtils;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * 打印服务-业务数据源
 *
 * @author wangkai
 * @since 2023-08-07
 */
public interface IBizPrintService {
    /**
     * 查询业务数据
     *
     * @param orderId 业务数据ID
     * @return 数据
     */
    PrintModel getPrintData(Long orderId);

    /**
     * 处理数据集合，以及模板写入数据
     *
     * @param obj             json数据
     * @param orderCodeList   订单编号
     * @param productCodeList 产品编号
     */
    default void dealPrintData(JSONObject obj, List<String> orderCodeList, List<String> productCodeList) {

    }

    /**
     * 检查打印单据是否包含附件以及附件是否正常
     *
     * @param orderId 单据id
     * @return CheckPrintDataAttachmentVo
     */
    default CheckPrintDataAttachmentVo checkPrintDataAttachment(Long orderId) {
        return CheckPrintDataAttachmentVo.defaultCheckAttachmentVo();
    }


    /**
     * 获得订单编号和收款账户Vo
     *
     * @param orderId 单据id
     * @return 单机编号
     */
    default BizExcelPrintCodeAccountVo loadOrderCodeAndAccountId(Long orderId) {
        return new BizExcelPrintCodeAccountVo();
    }


    /**
     * 需要特殊字段
     *
     * @return 特殊字段集合
     */
    default List<String> specialFields() {
        return Lists.newArrayList();
    }


    /**
     * 处理特殊字段
     *
     * @param obj      处理完毕的数据集合
     * @param printKey 对应中文key
     */
    default String specialProcessingFields(JSONObject obj, String printKey) {
        return StringUtils.EMPTY;
    }

    default void specialDealProcessingFields(JSONObject obj, long orderId) {
    }

    /**
     * 打印是需要特殊处理的的字符 比如 截取
     *
     * @param obj 打印的数据
     */
    default void specialPrintPreviewFields(JSONObject obj) {

    }

    /**
     * 获取附件/产品关联文件处理
     */
    default List<BizFileResp> getAttachment(Long orderId, AttachmentTypeEnum attachmentTypeEnum) {
        return Lists.newArrayList();
    }


    /**
     * 获得订单编号和收款账户Vo
     *
     * @return 单机编号
     */
    default List<BizExcelPrintCodeAccountVo> loadOrderCodeAndAccountIds(List<Long> orderIds) {
        return CollUtil.newArrayList();
    }

    default List<PrintModel> getPrintDataList(List<Long> orderIds) {
        List<PrintModel> printModels = new ArrayList<>();
        orderIds.forEach(orderId -> {
            PrintModel printData = getPrintData(orderId);
            if (Objects.isNull(printData)) {
                return;
            }
            printData.setFormId(orderId);
            printModels.add(printData);
        });
        return printModels;
    }

    /**
     * 获取签名信息
     *
     * @param orderIds 订单id集合
     * @return 签名信息
     */
    default Map<String, String> getSignatureMap(List<Long> orderIds) {
        return Maps.newHashMap();
    }

    /**
     * 获取填充附件内容
     *
     * @param orderIdList 订单id集合
     * @return 填充附件内容
     */
    default Map<Long, BizAttachmentVo> getFillAttachmentInformation(List<Long> orderIdList) {
        return Maps.newHashMap();
    }

}
