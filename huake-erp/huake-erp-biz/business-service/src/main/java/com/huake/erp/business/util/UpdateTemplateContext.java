package com.huake.erp.business.util;

import cn.hutool.core.map.MapUtil;
import cn.hutool.core.text.CharSequenceUtil;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.msg.BusinessCenterErrorCode;
import com.huake.erp.user.annotation.UpdateBillTemplateData;
import com.huake.erp.user.service.IBizUpdateTemplateService;
import org.springframework.beans.BeansException;
import org.springframework.context.ApplicationContext;
import org.springframework.context.ApplicationContextAware;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;
import java.util.HashMap;
import java.util.Map;

/**
 * @author alan
 * @since 2024-05-16
 */
@Component
public class UpdateTemplateContext implements ApplicationContextAware {

    @Resource
    private ApplicationContext applicationContext;

    private static final Map<String, Class<?>> INTERFACE_MAP = new HashMap<>();

    /**
     * 获取业务数据源方法
     *
     * @param billType 单据类型
     * @param dataCode 数据源代码
     * @return 数据源方法
     */
    public IBizUpdateTemplateService getBizInterface(Integer billType, int dataCode) {
        BizSourceBillTypeEnum billTypeEnum = BizSourceBillTypeEnum.getByValue(billType);
        Class<?> clazz = INTERFACE_MAP.get(getKey(billTypeEnum, dataCode));
        if (clazz == null) {
            throw new ServiceException(BusinessCenterErrorCode.E39487, billTypeEnum.getDesc());
        }
        return (IBizUpdateTemplateService) this.applicationContext.getBean(clazz);
    }


    @Override
    public void setApplicationContext(ApplicationContext applicationContext) throws BeansException {
        this.applicationContext = applicationContext;
        // 遍历带有PrintTemplateData注释的类
        Map<String, Object> beans = applicationContext.getBeansWithAnnotation(UpdateBillTemplateData.class);
        if (MapUtil.isNotEmpty(beans)) {
            for (Object serviceBean : beans.values()) {
                UpdateBillTemplateData ptd = serviceBean.getClass().getAnnotation(UpdateBillTemplateData.class);
                BizSourceBillTypeEnum billType = ptd.billType();
                int dataCode = ptd.dataCode();
                INTERFACE_MAP.put(getKey(billType, dataCode), serviceBean.getClass());
            }
        }
    }

    private String getKey(BizSourceBillTypeEnum billType, int dataCode) {
        return CharSequenceUtil.format("{}:{}", billType.getDesc(), dataCode);
    }
}
