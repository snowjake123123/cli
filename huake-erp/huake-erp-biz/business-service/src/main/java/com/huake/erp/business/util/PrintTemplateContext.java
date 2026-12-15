package com.huake.erp.business.util;

import cn.hutool.core.map.MapUtil;
import cn.hutool.core.text.CharSequenceUtil;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.model.base.msg.BusinessCenterErrorCode;
import com.huake.erp.model.system.enums.SysRuleBillCodeEnum;
import com.huake.erp.user.annotation.PrintTemplateData;
import com.huake.erp.user.service.IBizPrintService;
import com.huake.erp.user.service.ICommonPrintService;
import org.springframework.beans.BeansException;
import org.springframework.context.ApplicationContext;
import org.springframework.context.ApplicationContextAware;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;
import java.util.HashMap;
import java.util.Map;

/**
 * @author wangkai
 * @since 2023-08-08
 */
@Component
public class PrintTemplateContext implements ApplicationContextAware {

    @Resource
    private ApplicationContext applicationContext;

    private static final Map<String, Class<?>> INTERFACE_MAP = new HashMap<>();

    /**
     * 获取业务数据源方法
     *
     * @param billCode 单据代码
     * @param dataCode 数据源代码
     * @return 数据源方法
     */
    public IBizPrintService getBizInterface(String billCode, String dataCode) {
        SysRuleBillCodeEnum billType = SysRuleBillCodeEnum.getByCode(billCode);
        Class<?> clazz = INTERFACE_MAP.get(getKey(billType, dataCode));
        if (clazz == null) {
            throw new ServiceException(BusinessCenterErrorCode.E39486, billType.getDesc());
        }
        return (IBizPrintService) this.applicationContext.getBean(clazz);
    }

    /**
     * 获取通用数据源方法
     *
     * @param dataCode 数据源代码
     * @return 数据源方法
     */
    public ICommonPrintService getCommonInterface(String dataCode) {
        Class<?> clazz = INTERFACE_MAP.get(getKey(SysRuleBillCodeEnum.NONE, dataCode));
        if (clazz == null) {
            throw new ServiceException(BusinessCenterErrorCode.E39486, "");
        }
        return (ICommonPrintService) this.applicationContext.getBean(clazz);
    }

    @Override
    public void setApplicationContext(ApplicationContext applicationContext) throws BeansException {
        this.applicationContext = applicationContext;
        // 遍历带有PrintTemplateData注释的类
        Map<String, Object> beans = applicationContext.getBeansWithAnnotation(PrintTemplateData.class);
        if (MapUtil.isNotEmpty(beans)) {
            for (Object serviceBean : beans.values()) {
                PrintTemplateData ptd = serviceBean.getClass().getAnnotation(PrintTemplateData.class);
                SysRuleBillCodeEnum billType = ptd.billType();
                String dataCode = ptd.dataCode();
                INTERFACE_MAP.put(getKey(billType, dataCode), serviceBean.getClass());
            }
        }
    }

    private String getKey(SysRuleBillCodeEnum billType, String dataCode) {
        return CharSequenceUtil.format("{}:{}", billType.getCode(), dataCode);
    }
}
