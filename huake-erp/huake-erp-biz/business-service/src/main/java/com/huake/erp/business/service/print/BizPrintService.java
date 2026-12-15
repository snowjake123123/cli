package com.huake.erp.business.service.print;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.text.CharSequenceUtil;
import cn.hutool.core.util.NumberUtil;
import cn.hutool.core.util.StrUtil;
import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import com.alibaba.fastjson2.filter.ContextValueFilter;
import com.huake.erp.business.util.PrintTemplateContext;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.base.model.PrintModel;
import com.huake.erp.model.base.msg.AdminErrorCode;
import com.huake.erp.model.base.msg.BusinessCenterErrorCode;
import com.huake.erp.model.system.entity.SysPrintTemplate;
import com.huake.erp.model.system.entity.SysPrintTemplateData;
import com.huake.erp.model.system.entity.SysRuleBill;
import com.huake.erp.model.system.enums.SysParamKeyEnum;

import com.huake.erp.print.annotation.NoFormatBigDecimal;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.system.service.SysPrintTemplateDataService;
import com.huake.erp.system.service.SysPrintTemplateService;
import com.huake.erp.system.service.rule.SysRuleBillService;
import com.huake.erp.system.util.DecimalFormatUtil;
import com.huake.erp.system.util.SystemConfigCache;
import com.huake.erp.user.service.IBizPrintService;
import com.huake.erp.user.service.ICommonPrintService;
import com.huake.erp.user.util.PrintTemplateUtil;
import com.huake.erp.user.vo.resp.SysDecimalRespVo;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.lang.reflect.Field;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * @author wangkai
 * @since 2023-08-12
 */
@Service
@Slf4j
public class BizPrintService {
    // 公司ID
    private static final String PRINT_ORG_ID_KEY = "printOrgId";
    // 用户ID
    private static final String PRINT_USER_ID_KEY = "printUserId";
    // 客户ID
    private static final String PRINT_CUSTOMER_ID_KEY = "printCustomerId";
    // 联系人ID
    private static final String PRINT_CUSTOMER_CONTACT_ID_KEY = "printCustomerContactId";
    private static final String PRINT_ORDER_FLOW_STATUS_KEY = "orderFlowStatus";
    /**
     * 通用数据Key
     */
    private static final List<String> COMMON_KEYS = CollUtil.toList(
            PRINT_USER_ID_KEY,
            PRINT_CUSTOMER_ID_KEY,
            PRINT_ORG_ID_KEY,
            PRINT_CUSTOMER_CONTACT_ID_KEY,
            PRINT_ORDER_FLOW_STATUS_KEY
    );
    @Resource
    private PrintTemplateContext printTemplateContext;
    @Resource
    private SysRuleBillService sysRuleBillService;
    @Resource
    private SysPrintTemplateService sysPrintTemplateService;
    @Resource
    private SysPrintTemplateDataService sysPrintTemplateDataService;

    /**
     * 格式化数据
     *
     * @param dataObj    接口返回数据
     * @param dataCode   数据源代码，作为初始前缀Key
     * @param columnList 有效字段，仅返回在该list的数据
     * @return 扁平化Key: 数据
     */
    private static Map<String, Object> formatData(Object dataObj, String dataCode, List<String> columnList) {
        // 获取系统配置
        SysDecimalRespVo config = SystemConfigCache.getConfig(DecimalFormatUtil.AMOUNT_SETTING_KEY);
        Boolean zeroSwitch = config.getZeroSwitch();
        Integer decimalDigit = config.getDecimalDigit();
        String json = JSON.toJSONString(dataObj, (ContextValueFilter) (context, object, name, value) -> {
            if (value instanceof BigDecimal decimalValue) {
                Class<?> aClass = object.getClass();
                boolean isFormat = true;
                try {
                    Field field = aClass.getDeclaredField(name);
                    field.setAccessible(true);
                    if (field.isAnnotationPresent(NoFormatBigDecimal.class)) {
                        isFormat = false;
                    }
                } catch (NoSuchFieldException e) {

                }
                if (!isFormat) {
                    return decimalValue.stripTrailingZeros().toPlainString();
                }
                if (zeroSwitch) {
                    BigDecimal stripped = decimalValue.stripTrailingZeros();
                    int currentScale = stripped.scale();
                    if (currentScale < decimalDigit) {
                        stripped = stripped.setScale(decimalDigit, RoundingMode.UNNECESSARY);
                    }
                    return stripped.toPlainString();
                } else {
                    return decimalValue.stripTrailingZeros().toPlainString();
                }
            }
            return value;
        });
        Map<String, Object> map = new HashMap<>();
        if (JSON.isValidObject(json)) {
            JSONObject jsonObject = JSON.parseObject(json);
            JSONObject flattenedJson = new JSONObject();
            flattenJSONObject(jsonObject, dataCode, flattenedJson, columnList);
            map.putAll(flattenedJson);
        } else if (JSON.isValidArray(json)) {
            JSONArray jsonArray = JSON.parseArray(json);
            JSONArray flattenedArray = new JSONArray();
            flattenJSONArray(jsonArray, dataCode, flattenedArray, columnList);
            map.put(dataCode, flattenedArray);
        } else {
            map.put(dataCode, dataObj);
        }
        return map;
    }

    /**
     * 扁平化处理JSONObject
     *
     * @param jsonObject    JSON对象
     * @param preKey        前缀Key
     * @param flattenedJson 处理后的对象
     * @param columnList    有效字段
     */
    private static void flattenJSONObject(JSONObject jsonObject,
                                          String preKey,
                                          JSONObject flattenedJson,
                                          List<String> columnList) {
        for (String key : jsonObject.keySet()) {
            String value = jsonObject.getString(key);
            String fullKey = getFlattenedKey(preKey, key);
            if (JSON.isValidObject(value)) {
                JSONObject jsonObj = JSON.parseObject(value);
                flattenJSONObject(jsonObj, fullKey, flattenedJson, columnList);
            } else if (JSON.isValidArray(value)) {
                if (!columnList.contains(fullKey) && !COMMON_KEYS.contains(fullKey)) {
                    continue;
                }
                JSONArray jsonArr = JSON.parseArray(value);
                JSONArray flattenedArray = new JSONArray();
                flattenJSONArray(jsonArr, fullKey, flattenedArray, columnList);
                flattenedJson.put(fullKey, flattenedArray);
            } else {
                if (columnList.contains(fullKey) || COMMON_KEYS.contains(fullKey)) {
                    flattenedJson.put(fullKey, value);
                }
            }
        }
    }

    /**
     * 扁平化处理JSONArray
     *
     * @param jsonArray      JSON数组
     * @param preKey         前缀Key
     * @param flattenedArray 处理后的数组
     * @param columnList     有效字段
     */
    private static void flattenJSONArray(JSONArray jsonArray,
                                         String preKey,
                                         JSONArray flattenedArray,
                                         List<String> columnList) {
        int length = jsonArray.size();
        for (int i = 0; i < length; i++) {
            String value = jsonArray.getString(i);
            if (JSON.isValidObject(value)) {
                JSONObject jsonObj = JSON.parseObject(value);
                JSONObject flattenedJson = new JSONObject();
                flattenJSONObject(jsonObj, preKey, flattenedJson, columnList);
                flattenedArray.add(flattenedJson);
            } else if (JSON.isValidArray(value)) {
                JSONArray jsonArr = JSON.parseArray(value);
                JSONArray flattenedNestedArray = new JSONArray();
                flattenJSONArray(jsonArr, preKey, flattenedNestedArray, columnList);
                flattenedArray.add(flattenedNestedArray);
            } else {
                flattenedArray.add(value);
            }
        }
    }

    /**
     * 生成通用数据接口参数
     *
     * @param bizData 业务数据
     * @return 通用数据参数
     */
    private static PrintModel createCommonParam(Map<String, Object> bizData) {
        PrintModel param = new PrintModel();
        SecurityUserInfo user = SecurityUtil.getUser();
        param.setPrintOrgId(NumberUtil.parseLong(
                (String) bizData.get(PRINT_ORG_ID_KEY),
                user.getOrgId()));
        param.setPrintUserId(NumberUtil.parseLong(
                (String) bizData.get(PRINT_USER_ID_KEY),
                user.getUserId()));
        param.setPrintCustomerId(NumberUtil.parseLong(
                (String) bizData.get(PRINT_CUSTOMER_ID_KEY),
                -1L));
        param.setPrintCustomerContactId(NumberUtil.parseLong(
                (String) bizData.get(PRINT_CUSTOMER_CONTACT_ID_KEY),
                -1L));
        param.setOrderFlowStatus(NumberUtil.parseInt((
                String) bizData.get(PRINT_ORDER_FLOW_STATUS_KEY)));
        return param;
    }

    /**
     * 拼装扁平化Key
     *
     * @param preKey 前缀
     * @param key    当前key
     * @return 前缀.当前key
     */
    private static String getFlattenedKey(String preKey, String key) {
        if (preKey.isEmpty() || COMMON_KEYS.contains(key)) {
            return key;
        }
        return CharSequenceUtil.format("{}:{}", preKey, key);
    }

    /**
     * 打印数据获取
     *
     * @param templateId 打印模板ID
     * @param orderId    业务订单ID
     * @return HashMap
     */
    public Map<String, Object> getPrintData(Long templateId, Long orderId) {
        if (Objects.isNull(templateId) || Objects.equals(templateId, NumberConstants.LONG_ZERO)) {
            throw new ServiceException(BusinessCenterErrorCode.E39464);
        }
        // 查询打印模板
        SysPrintTemplate template = sysPrintTemplateService.queryById(templateId);
        if (Objects.isNull(template)) {
            throw new ServiceException(BusinessCenterErrorCode.E39464);
        }
        // 查询系统单据
        SysRuleBill bill = sysRuleBillService.getById(template.getBillId());
        if (Objects.isNull(bill) || CharSequenceUtil.isEmpty(template.getTemplateContent())) {
            throw new ServiceException(AdminErrorCode.TEMPLATE_SET_UP_ERROR);
        }
        // 解析打印模板绑定字段 - 以数据源分组
        Map<String, List<String>> dataGroupMap = PrintTemplateUtil.getBindGroupByData(template);
        // 解析打印模板绑定数据源
        List<String> tmpDataCodeList = PrintTemplateUtil.getTemplateDataCode(dataGroupMap);
        if (CollUtil.isEmpty(tmpDataCodeList)) {
            return new HashMap<>();
        }
        // 查询数据源
        List<SysPrintTemplateData> tmpDataList = sysPrintTemplateDataService.listData(
                bill.getId(), tmpDataCodeList);

        Map<String, Object> rsMap = new HashMap<>();
        if (CollUtil.isEmpty(tmpDataList)) {
            return rsMap;
        }
        // 调用业务数据源
        Map<String, Object> bizData = callBizService(dataGroupMap, tmpDataList, bill, orderId);
        rsMap.putAll(bizData);
        // 生成参数
        PrintModel param = createCommonParam(bizData);
        // 调用通用数据源
        Map<String, Object> commonData = callCommonService(dataGroupMap, tmpDataList, param, bill);
        rsMap.putAll(commonData);
        COMMON_KEYS.forEach(rsMap::remove);
        return rsMap;
    }

    /**
     * 调用业务数据源接口
     *
     * @param dataGroupMap 数据源绑定字段
     * @param tmpDataList  数据源
     * @param bill         单据
     * @param orderId      订单id
     * @return 数据
     */
    public Map<String, Object> callBizService(Map<String, List<String>> dataGroupMap,
                                              List<SysPrintTemplateData> tmpDataList,
                                              SysRuleBill bill,
                                              Long orderId) {
        // 业务数据源
        List<SysPrintTemplateData> bizTmpDataList = tmpDataList.stream()
                .filter(d -> !Objects.equals(d.getBillId(), -1L)).toList();
        Map<String, Object> data = new HashMap<>();
        for (SysPrintTemplateData tmpData : bizTmpDataList) {
            // 获取数据源接口
            IBizPrintService printService = printTemplateContext.getBizInterface(
                    bill.getBillCode(), tmpData.getDataCode());
            // 调用接口获取数据
            PrintModel printData = printService.getPrintData(orderId);
            // 绑定字段
            List<String> columnList = dataGroupMap.get(tmpData.getDataCode());
            // 格式化数据
            Map<String, Object> map = formatData(printData, tmpData.getDataCode(), columnList);
            data.putAll(map);
        }
        return data;
    }

    /**
     * 调用通用数据源接口
     *
     * @param dataGroupMap 数据源绑定字段
     * @param tmpDataList  数据源
     * @param bill
     * @return 数据
     */
    public Map<String, Object> callCommonService(Map<String, List<String>> dataGroupMap,
                                                 List<SysPrintTemplateData> tmpDataList,
                                                 PrintModel param, SysRuleBill bill) {
        // 业务数据源
        List<SysPrintTemplateData> commonTmpDataList = tmpDataList.stream()
                .filter(d -> Objects.equals(d.getBillId(), -1L)).toList();
        Map<String, Object> data = new HashMap<>();
        for (SysPrintTemplateData tmpData : commonTmpDataList) {
            // 获取数据源接口
            ICommonPrintService printService = printTemplateContext.getCommonInterface(tmpData.getDataCode());
            // 调用接口获取数据
            Object printData = printService.getPrintData(param);
            // 绑定字段
            List<String> columnList = dataGroupMap.get(tmpData.getDataCode());
            // 格式化数据
            Map<String, Object> map = formatData(printData, tmpData.getDataCode(), columnList);
            if ("commonCompany".equals(tmpData.getDataCode())) {
                String billId = StrUtil.toString(bill.getId());
                String approvalSealControl = SystemConfigCache.getParam(SysParamKeyEnum.APPROVAL_SEAL_CONTROL.getParamKey());
                String previewSealControl = SystemConfigCache.getParam(SysParamKeyEnum.PREVIEW_SEAL_CONTROL.getParamKey());

                boolean needRemove = PrintTemplateUtil.checkNeedRemoveSeal(billId, approvalSealControl, previewSealControl, param.getOrderFlowStatus());

                if (needRemove) {
                    map.remove("commonCompany:contractualOfficialSealPath");
                    map.remove("commonCompany:officialSealPath");
                    map.remove("commonCompany:customSeal1Path");
                    map.remove("commonCompany:customSeal2Path");
                    map.remove("commonCompany:customSeal3Path");
                }
            }
            data.putAll(map);
        }
        return data;
    }
}
