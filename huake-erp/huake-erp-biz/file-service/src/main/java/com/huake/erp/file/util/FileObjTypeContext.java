package com.huake.erp.file.util;

import cn.hutool.core.map.MapUtil;
import com.huake.erp.file.annotation.FileObjTypeData;
import com.huake.erp.file.service.IFileObjService;
import com.huake.erp.model.base.enums.FileObjTypeEnum;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeansException;
import org.springframework.context.ApplicationContext;
import org.springframework.context.ApplicationContextAware;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * @author zhangfan
 * @since 2024-05-23
 */
@Component
@Slf4j
public class FileObjTypeContext implements ApplicationContextAware {

    @Resource
    private ApplicationContext applicationContext;

    private static final Map<Integer, Class<?>> OBJ_TYPE_MAP = new HashMap<>();
    private static final Map<Integer, List<Class<?>>> OBJ_TYPE_MAP_LIST = new HashMap<>();

    /**
     * 获取单据编号方法
     *
     * @param objType 文件上传类型
     * @return 获取单据编号方法
     */
    public IFileObjService getBizInterface(Integer objType) {
        FileObjTypeEnum objTypeData = FileObjTypeEnum.getByObjType(objType);
        Class<?> clazz = OBJ_TYPE_MAP.get(objTypeData.getObjType());
        if (clazz == null) {
            return null;
        }
        return (IFileObjService) this.applicationContext.getBean(clazz);
    }

    @Override
    public void setApplicationContext(ApplicationContext applicationContext) throws BeansException {
        this.applicationContext = applicationContext;
        // 遍历带有PrintTemplateData注释的类
        Map<String, Object> beans = applicationContext.getBeansWithAnnotation(FileObjTypeData.class);
        if (MapUtil.isNotEmpty(beans)) {
            for (Object serviceBean : beans.values()) {
                FileObjTypeData ptd = serviceBean.getClass().getAnnotation(FileObjTypeData.class);
                FileObjTypeEnum[] objType = ptd.objType();
                for (FileObjTypeEnum fileObjTypeEnum : objType) {
                    OBJ_TYPE_MAP.put(fileObjTypeEnum.getObjType(), serviceBean.getClass());
                    List<Class<?>> list = OBJ_TYPE_MAP_LIST.getOrDefault(fileObjTypeEnum.getObjType(), new ArrayList<>());
                    list.add(serviceBean.getClass());
                    OBJ_TYPE_MAP_LIST.put(fileObjTypeEnum.getObjType(), list);
                }
            }
        }
    }
}
