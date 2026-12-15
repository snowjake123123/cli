package com.huake.erp.user.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.user.dao.SysDictDataMapper;
import com.huake.erp.user.entity.SysDictData;
import com.huake.erp.user.vo.req.SysDictDataReqVo;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 字典 业务层处理
 *
 * @author ruoyi
 */
@Service
public class SysDictDataService extends ServiceImpl<SysDictDataMapper, SysDictData> {

    @Resource
    private SysDictDataMapper dictDataMapper;

    /**
     * 根据条件分页查询字典数据
     *
     * @param dictData 字典数据信息
     * @return 字典数据集合信息
     */
    @Cacheable(cacheNames = "dict:selectDictDataList", unless = "#result.data == null || #result.data?.size() == 0")
    public BaseResult<Page<SysDictData>> selectDictDataList(SysDictDataReqVo dictData) {
        Integer pageNum = dictData.getPageNum();
        Integer pageSize = dictData.getPageSize();
        Page<SysDictData> page = new Page<>(pageNum, pageSize);
        return BaseResult.ofSuccess(dictDataMapper.selectDictDataList(page, dictData));
    }


    /**
     * 根据字典数据ID查询信息
     *
     * @param dictCode 字典数据ID
     * @return 字典数据
     */
    @Cacheable(cacheNames = "dict:selectDictDataById", unless = "#result == null")
    public SysDictData selectDictDataById(Long dictCode) {
        return dictDataMapper.selectDictDataById(dictCode);
    }


    @Cacheable(cacheNames = "dict:getDictDataByType", unless = "#result == null")
    public List<SysDictData> getDictDataByType(String dictType) {
        return dictDataMapper.selectDictDataByType(dictType);
    }

    /**
     * 字典map值转换为字典对象
     */
    public List<SysDictData> mapToDictData(Map<String, String> dictMap, String dictType) {
        List<SysDictData> dictDataList = new ArrayList<>();
        for (Map.Entry<String, String> entry : dictMap.entrySet()) {
            SysDictData sysDictData = new SysDictData();
            sysDictData.setDictLabel(entry.getKey());
            sysDictData.setDictValue(entry.getValue());
            sysDictData.setDictType(dictType);
            dictDataList.add(sysDictData);
        }
        return dictDataList;
    }

    public Map<String, String> getDictMap(String dictType) {
        List<SysDictData> dictData = list(new LambdaQueryWrapper<SysDictData>().eq(SysDictData::getDictType, dictType));
        return dictData.stream().collect(Collectors.toMap(SysDictData::getDictValue, SysDictData::getDictLabel));
    }

}
